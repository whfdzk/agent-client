package com.chenqian.desk.ai;

import com.chenqian.desk.config.AppProps;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 用一个假的模型接口，看说完、说到一半断了、被打断，各是什么结果。不联网 */
class HttpChatModelTest {

    private static final String PIECE = "data: {\"choices\":[{\"delta\":{\"content\":\"保修\"}}]}\n\n";

    private HttpServer server;
    private String reply;
    /** 不为空就说完 reply 以后卡住：连接不断，也不再来字 */
    private CountDownLatch hang;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", x -> {
            byte[] b = reply.getBytes(StandardCharsets.UTF_8);
            x.sendResponseHeaders(200, 0);
            x.getResponseBody().write(b);
            x.getResponseBody().flush();
            if (hang != null) {
                await(hang);
            }
            x.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        if (hang != null) {
            hang.countDown();
        }
        server.stop(0);
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private ChatModel.Usage ask(StringBuilder said, boolean stopped) {
        return ask(said, () -> stopped, Duration.ofSeconds(1));
    }

    private ChatModel.Usage ask(StringBuilder said, BooleanSupplier stopped, Duration silent) {
        var config = new AppProps.Ai("http://127.0.0.1:" + server.getAddress().getPort(), "m", "k", "", "");
        return new HttpChatModel(config, new TokenCounter(), silent).stream("m", List.of(new ChatModel.Msg("user", "保修多久")), said::append, stopped);
    }

    @Test
    void 正常说完_用模型给的用量() {
        reply = PIECE + "data: {\"choices\":[],\"usage\":{\"prompt_tokens\":7,\"completion_tokens\":2}}\n\ndata: [DONE]\n\n";
        StringBuilder said = new StringBuilder();
        assertEquals(new ChatModel.Usage(7, 2, false), ask(said, false));
        assertEquals("保修", said.toString());
    }

    @Test
    void 说到一半断了_要报错_不能当成完整答案() {
        reply = PIECE;
        StringBuilder said = new StringBuilder();
        assertThrows(IllegalStateException.class, () -> ask(said, false));
        assertEquals("保修", said.toString());
    }

    @Test
    void 不发最后一行但说了讲完了_算正常() {
        reply = PIECE + "data: {\"choices\":[{\"delta\":{},\"finish_reason\":\"stop\"}]}\n\n";
        assertTrue(ask(new StringBuilder(), false).estimated());
    }

    @Test
    void 顾客点了停下_不算出错() {
        reply = PIECE;
        assertTrue(ask(new StringBuilder(), true).estimated());
    }

    @Test
    void 说到一半卡住_到时限就断开_当成出错() {
        reply = PIECE;
        hang = new CountDownLatch(1);
        StringBuilder said = new StringBuilder();
        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> assertThrows(IllegalStateException.class, () -> ask(said, false)));
        assertEquals("保修", said.toString());
    }

    @Test
    void 卡住的时候点停下_马上就停_不算出错() {
        reply = PIECE;
        hang = new CountDownLatch(1);
        StringBuilder said = new StringBuilder();
        long tapped = System.nanoTime() + 1_000_000_000L;
        assertTimeoutPreemptively(Duration.ofSeconds(5), () ->
                assertTrue(ask(said, () -> System.nanoTime() > tapped, Duration.ofSeconds(60)).estimated()));
        assertEquals("保修", said.toString());
    }
}

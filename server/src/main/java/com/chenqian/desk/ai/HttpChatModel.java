package com.chenqian.desk.ai;

import com.chenqian.desk.common.Json;
import com.chenqian.desk.config.AppProps;
import tools.jackson.databind.JsonNode;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** 真模型。用的是各家都兼容的 chat/completions 接口，换一家只改环境变量 */
public class HttpChatModel implements ChatModel {

    private final AppProps.Ai config;
    private final TokenCounter counter;
    private final Duration silent;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    /** 盯着有没有卡住。只看一眼时间，一个线程就够所有人用 */
    private final ScheduledExecutorService watcher = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "kf-ai-watch");
        t.setDaemon(true);
        return t;
    });

    /** 开口以后，30 秒没来新的一行，就当它卡住了 */
    public HttpChatModel(AppProps.Ai config, TokenCounter counter) {
        this(config, counter, Duration.ofSeconds(30));
    }

    HttpChatModel(AppProps.Ai config, TokenCounter counter, Duration silent) {
        this.config = config;
        this.counter = counter;
        this.silent = silent;
    }

    @Override
    public Usage stream(String model, List<Msg> messages, Consumer<String> onText, BooleanSupplier stopped) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(config.baseUrl().replaceAll("/$", "") + "/chat/completions"))
                .timeout(Duration.ofSeconds(90)) // 只管到对方开口。开口以后卡住，归下面的 watch 管
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + config.apiKey())
                .POST(HttpRequest.BodyPublishers.ofString(Json.write(Map.of("model", model, "messages", messages,
                        "stream", true, "stream_options", Map.of("include_usage", true)))))
                .build();
        try {
            HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
            AtomicLong lastNews = new AtomicLong(System.nanoTime());
            // 读下一行会一直等。太久没动静，或者顾客点了停下，就从外面把连接关掉，读的那头马上醒过来
            ScheduledFuture<?> watch = watcher.scheduleWithFixedDelay(() -> {
                if (stopped.getAsBoolean() || System.nanoTime() - lastNews.get() > silent.toNanos()) {
                    close(response.body());
                }
            }, 200, 200, TimeUnit.MILLISECONDS);
            // 用完自动关掉这个流，也就断开了和模型的连接。打断时它就不会继续生成、继续计费
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                if (response.statusCode() != 200) {
                    throw new IllegalStateException("模型返回 " + response.statusCode());
                }
                return readEvents(reader, lastNews, messages, onText, stopped);
            } finally {
                watch.cancel(false);
            }
        } catch (IOException e) {
            throw new IllegalStateException("模型没连上，或者说到一半没动静了：" + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("被中断了", e);
        }
    }

    /** 返回的是一行一行的 data: {...}，最后一行是 data: [DONE]，用了多少 token 在它前面那一行 */
    private Usage readEvents(BufferedReader reader, AtomicLong lastNews, List<Msg> messages, Consumer<String> onText,
                             BooleanSupplier stopped) throws IOException {
        StringBuilder full = new StringBuilder();
        boolean finished = false;
        for (String line = next(reader, stopped); line != null && !stopped.getAsBoolean(); line = next(reader, stopped)) {
            String data = line.startsWith("data:") ? line.substring(5).trim() : "";
            if (data.isEmpty()) {
                continue;
            }
            lastNews.set(System.nanoTime());
            if ("[DONE]".equals(data)) {
                finished = true;
                break;
            }
            JsonNode n = Json.tree(data);
            JsonNode text = n.path("choices").path(0).path("delta").path("content");
            if (text.isString()) {
                full.append(text.asString());
                onText.accept(text.asString());
            }
            // 模型自己说“讲完了”，也算正常结束。有的家不发最后那行 [DONE]
            finished |= n.path("choices").path(0).path("finish_reason").isString();
            if (n.path("usage").isObject()) {
                return new Usage(n.path("usage").path("prompt_tokens").asInt(), n.path("usage").path("completion_tokens").asInt(), false);
            }
        }
        if (!finished && !stopped.getAsBoolean()) {
            // 没说完连接就断了。当成正常结束的话，半句话会被当成完整答案存下来，还会留给别人用
            throw new IllegalStateException("模型说到一半断了");
        }
        // 半路打断，或者这家不返回用量：自己估，账不能漏记
        int prompt = messages.stream().mapToInt(m -> counter.count(m.content())).sum();
        return new Usage(prompt, counter.count(full.toString()), true);
    }

    /** 读下一行。连接是顾客点停下才关的，就当读完了；是卡住太久关的，往外报错 */
    private static String next(BufferedReader reader, BooleanSupplier stopped) throws IOException {
        try {
            return reader.readLine();
        } catch (IOException e) {
            if (stopped.getAsBoolean()) {
                return null;
            }
            throw e;
        }
    }

    private static void close(InputStream body) {
        try {
            body.close();
        } catch (IOException ignored) {
            // 本来就是要断开，关不上也不用管
        }
    }
}

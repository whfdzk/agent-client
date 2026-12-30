package com.chenqian.desk.auth;

import com.chenqian.desk.common.R;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 换个写法的网址，能不能绕过权限。不用连数据库和 Redis */
class AuthInterceptorTest {

    @RestController
    static class Fake {
        @GetMapping({"/api/admin/x", "/api/agent/x", "/api/orders"})
        R<String> x() {
            return R.ok("进来了");
        }
    }

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        TokenService tokens = mock(TokenService.class);
        when(tokens.find("customer")).thenReturn(new LoginUser(1, "阿北", "customer"));
        when(tokens.find("agent")).thenReturn(new LoginUser(2, "小何", "agent"));
        when(tokens.find("admin")).thenReturn(new LoginUser(3, "店长", "admin"));
        mvc = MockMvcBuilders.standaloneSetup(new Fake()).addMappedInterceptors(new String[]{"/api/**"}, new AuthInterceptor(tokens)).build();
    }

    private int status(String url, String token) throws Exception {
        return mvc.perform(get(URI.create(url)).header("Authorization", "Bearer " + token)).andReturn().getResponse().getStatus();
    }

    @Test
    void 换着写法也进不了后台() throws Exception {
        for (String url : List.of("/api/admin/x", "/api/%61dmin/x", "/api/admin;a=1/x", "/%61pi/admin/x")) {
            assertEquals(403, status(url, "customer"), url);
            assertEquals(403, status(url, "agent"), url);
            assertEquals(401, status(url, "nobody"), url);
        }
        assertEquals(403, status("/api/%61gent/x", "customer"));
    }

    @Test
    void 该进的照样进() throws Exception {
        assertEquals(200, status("/api/admin/x", "admin"));
        assertEquals(200, status("/api/agent/x", "agent"));
        assertEquals(200, status("/api/orders", "customer"));
    }
}

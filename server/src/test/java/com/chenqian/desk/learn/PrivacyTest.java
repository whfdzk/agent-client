package com.chenqian.desk.learn;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PrivacyTest {

    @Test
    void 电话单号邮箱都抹掉_普通的数字留着() {
        assertEquals("给（电话）打过了，订单（单号），邮箱（邮箱）", Privacy.clean("给13812345678打过了，订单2026122501371021，邮箱a.b@test.com"));
        assertEquals("快递（单号）", Privacy.clean("快递XD880007919"));
        assertEquals("签收 7 天内可以退，运费 12 元，型号 K1", Privacy.clean("签收 7 天内可以退，运费 12 元，型号 K1"));
    }
}

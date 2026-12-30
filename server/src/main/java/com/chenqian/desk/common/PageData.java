package com.chenqian.desk.common;

import java.util.List;

public record PageData<T>(long total, List<T> list) {}

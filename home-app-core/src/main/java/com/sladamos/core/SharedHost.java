package com.sladamos.core;

import javax.sql.DataSource;

public record SharedHost(String name, DataSource dataSource) {}

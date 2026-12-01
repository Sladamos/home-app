package com.sladamos.book.infrastructure.cover;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("books.covers.supabase")
public record SupabaseStorageProperties(String url, String bucket, String serviceKey) {}

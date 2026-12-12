package com.dedsec.lab.core.net

import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps
import okhttp3.HttpUrl.Companion.toHttpUrl

object DoH {
    private const val ENDPOINT = "https://cloudflare-dns.com/dns-query"

    fun client(base: OkHttpClient): OkHttpClient {
        val dns = DnsOverHttps.Builder()
            .client(base)
            .url(ENDPOINT.toHttpUrl())
            .includeIPv6(false)
            .build()
        return base.newBuilder().dns(dns).build()
    }
}

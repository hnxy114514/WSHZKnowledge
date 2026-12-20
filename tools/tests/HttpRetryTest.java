package com.lizard.hsknowledge;

/**
 * 桌面单测：登录失败时「该不该重试」的判定（Http.isNetworkError）。
 *
 * 背景：朋友真机登录报了一串
 * `unexpected end of stream on com.android.okhttp.Address@...`，
 * 这个异常以前既没被翻译成人话、也没有第二次机会。
 * 判定必须同时做到：网络抖动要重试，业务错误不能重试（重试只会拖时间、还可能被限流）。
 */
public class HttpRetryTest {
    public static void main(String[] a) {
        T.o("Http.isNetworkError —— 网络抖动（可重试）");
        T.ok(Http.isNetworkError(new java.io.IOException("unexpected end of stream on com.android.okhttp.Address@1234")),
                "unexpected end of stream（真机报过的原文）");
        T.ok(Http.isNetworkError(new java.io.IOException("Connection reset")), "Connection reset");
        T.ok(Http.isNetworkError(new java.io.IOException("connection reset by peer")), "reset by peer");
        T.ok(Http.isNetworkError(new java.io.IOException("Broken pipe")), "broken pipe");
        T.ok(Http.isNetworkError(new java.io.IOException("Connection closed by peer")), "closed by peer");
        T.ok(Http.isNetworkError(new java.io.IOException("timeout")), "timeout");
        T.ok(Http.isNetworkError(new java.io.IOException("Failed to connect to github.com")), "failed to connect");
        T.ok(Http.isNetworkError(new java.io.IOException("Unable to resolve host")), "DNS 解析失败");
        T.ok(Http.isNetworkError(new java.io.IOException("ECONNREFUSED")), "ECONNREFUSED");
        T.ok(Http.isNetworkError(new Exception("socket closed")), "socket closed");
        T.ok(Http.isNetworkError(new Exception("okhttp 内部错误")), "含 okhttp 字样");
        // 任何 IOException 天然算网络层
        T.ok(Http.isNetworkError(new java.io.IOException()), "空消息的 IOException 也算");
        T.ok(Http.isNetworkError(new java.net.UnknownHostException("github.com")), "UnknownHostException 是 IOException 子类");

        T.o("Http.isNetworkError —— 业务错误（不重试）");
        T.ok(!Http.isNetworkError(new Exception("HTTP 400 {\"error\":\"invalid_client\"}")), "HTTP 400 不重试");
        T.ok(!Http.isNetworkError(new Exception("HTTP 403 {\"error\":\"rate limited\"}")), "HTTP 403 不重试");
        T.ok(!Http.isNetworkError(new Exception("HTTP 422")), "HTTP 422 不重试");
        T.ok(!Http.isNetworkError(new Exception("HTTP 500 服务器炸了")), "HTTP 500 不重试（是服务端答复，不是断线）");
        T.ok(!Http.isNetworkError(null), "null 不算");

        T.o("Http.isNetworkError —— 别把无关异常当网络");
        T.ok(!Http.isNetworkError(new IllegalArgumentException("bad arg")), "参数错误不重试");
        T.ok(!Http.isNetworkError(new RuntimeException("json parse error")), "解析错误不重试");

        T.done("HttpRetryTest");
    }
}

package com.emm.justchill.core.backup.drive

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.rules.ExternalResource
import java.net.InetAddress
import java.net.InetSocketAddress

class LocalDrive : ExternalResource() {

    val requests: MutableList<DriveRequest> = mutableListOf()
    private val answers: ArrayDeque<DriveReply> = ArrayDeque()
    private val server: HttpServer = HttpServer.create(InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0)

    val address: String get() = "http://127.0.0.1:${server.address.port}"

    fun answers(body: String, status: Int = 200) {
        answers += DriveReply(status, body.toByteArray())
    }

    public override fun after(): Unit = server.stop(0)

    override fun before() {
        server.createContext("/") { exchange -> exchange.use(::answer) }
        server.start()
    }

    private fun answer(exchange: HttpExchange) {
        requests += DriveRequest(
            line = "${exchange.requestMethod} ${exchange.requestURI}",
            token = exchange.requestHeaders.getFirst("Authorization"),
            contentType = exchange.requestHeaders.getFirst("Content-Type"),
            body = exchange.requestBody.readBytes().toString(Charsets.ISO_8859_1),
        )
        val reply: DriveReply = answers.removeFirst()
        exchange.sendResponseHeaders(reply.status, reply.body.size.toLong())
        exchange.responseBody.write(reply.body)
    }
}

class DriveRequest(val line: String, val token: String?, val contentType: String?, val body: String)

private class DriveReply(val status: Int, val body: ByteArray)

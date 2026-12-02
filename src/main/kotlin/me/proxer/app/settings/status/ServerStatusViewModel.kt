package me.proxer.app.settings.status

import io.reactivex.Single
import me.proxer.app.MainApplication.Companion.USER_AGENT
import me.proxer.app.base.BaseViewModel
import me.proxer.app.util.extension.safeInject
import me.proxer.app.util.http.getString
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.chromium.net.CronetEngine
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

/**
 * @author Ruben Gees
 */
class ServerStatusViewModel : BaseViewModel<List<ServerStatus>>() {

    private companion object {
        // proxer.de redirects here; using the direct host also avoids networks that block proxer.de's IP.
        private val url = "https://status.proxer.me".toHttpUrl()
    }

    override val isLoginRequired = false

    override val dataSingle: Single<List<ServerStatus>>
        get() = Single.fromCallable { validate() }
            // Fetched via Cronet (Chromium stack): some networks reset plain OkHttp
            // connections to the status server, browser-fingerprinted clients pass.
            .flatMap {
                Single.fromCallable {
                    cronetEngine.getString(
                        url.toString(),
                        mapOf("User-Agent" to USER_AGENT, "Connection" to "close")
                    )
                }
            }
            .map { Jsoup.parse(it) }
            .map { scrape(it) }

    private val cronetEngine by safeInject<CronetEngine>()

    private fun scrape(document: Document): List<ServerStatus> {
        // Current status page (Cachet) server-renders one <li data-component="component"> per entry,
        // with the name in h3[data-slot="title"] and the status text in [data-slot="status"] span.
        val fromStatusPage = document.select("li[data-component=component]").map { li ->
            val name = li.selectFirst("h3[data-slot=title]")?.text()?.trim().orEmpty()
            val status = li.selectFirst("[data-slot=status] span")?.text()?.trim().orEmpty()

            ServerStatus(
                name = name,
                number = li.attr("data-component-id").toIntOrNull() ?: -1,
                type = when {
                    name.contains("stream", ignoreCase = true) -> ServerType.STREAM
                    name.contains("manga", ignoreCase = true) -> ServerType.MANGA
                    else -> ServerType.MAIN
                },
                online = status.equals("operational", ignoreCase = true)
            )
        }

        return fromStatusPage.ifEmpty { scrapeLegacy(document) }
    }

    private fun scrapeLegacy(document: Document): List<ServerStatus> {
        return document.getElementsByTag("td").asSequence()
            .filter { it.children().none { child -> child.tagName() == "img" } }
            .flatMap { it.childNodes().asSequence() }
            .zipWithNext()
            .filter { (first, second) -> isNameNode(first) && isOnlineNode(second) }
            .map { (first, second) -> first as TextNode to second as Element }
            .map { (nameNode, onlineNode) ->
                val trimmedName = nameNode.text().trim().removeSuffix(":").removeSuffix(" *")
                val number = trimmedName.removePrefix("Server ").substringBefore(' ').toIntOrNull() ?: -1

                val type = when {
                    trimmedName.contains("stream", ignoreCase = true) -> ServerType.STREAM
                    trimmedName.contains("manga", ignoreCase = true) -> ServerType.MANGA
                    else -> ServerType.MAIN
                }

                val online = when {
                    onlineNode.text().equals("online", ignoreCase = true) -> true
                    else -> false
                }

                ServerStatus(trimmedName, number, type, online)
            }
            .sortedWith(compareBy { it.number })
            .toList()
    }

    private fun isNameNode(node: Node) = node is TextNode && node.text().contains("server", ignoreCase = true)

    private fun isOnlineNode(node: Node) = node is Element &&
        (node.text().equals("online", ignoreCase = true) || node.text().equals("offline", ignoreCase = true))
}

package dev.rec877.north

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** ホームの上部に並べるタイムライン1つ。リストは id が "list:リストのID" になる */
@Serializable
data class HomeTab(val id: String, val name: String, val description: String? = null) {
    val listId: String? get() = id.removePrefix(LIST_PREFIX).takeIf { id.startsWith(LIST_PREFIX) }

    companion object {
        private const val LIST_PREFIX = "list:"

        val LATEST = HomeTab("latest", "最新")
        val FOLLOWING = HomeTab("following", "フォロー中", "フォローしている人のポスト（自分のポストを除く）")
        val FOLLOWERS = HomeTab("followers", "フォロワー", "あなたをフォローしている人のポスト")
        val ALL = HomeTab("all", "全ユーザー", "north全体の新着ポスト")
        val RECOMMENDED = HomeTab("recommended", "おすすめ")
        val NEWS = HomeTab("news", "ニュース")
        val RANDOM = HomeTab("random", "ランダム", "過去のポストを無作為に表示")

        /** 追加できるもの（Web版の並び） */
        val BUILT_IN = listOf(LATEST, FOLLOWING, FOLLOWERS, ALL, RECOMMENDED, NEWS, RANDOM)

        /** 初期状態（Web版と同じ） */
        val DEFAULTS = listOf(LATEST, FOLLOWING, ALL)

        fun ofList(list: NorthList) = HomeTab(LIST_PREFIX + list.id, list.name, "@${list.owner.handle}")
    }
}

/**
 * ホームに並べるタイムラインの取得。
 *
 * northの決まりで、アプリのトークンが使えるのは公式API(/2)だけで、Web内部の /api には使えない。
 * 全ユーザー・フォロワー・ランダムは /2 に専用の窓口がないため、/2 の検索とユーザーのポストから組み立てる。
 */
class HomeTimelines(
    private val api: NorthApi,
    private val today: () -> LocalDate = LocalDate::now,
    private val random: Random = Random.Default,
) {
    private var followers: FollowersFeed? = null

    /** アカウントを切り替えたとき */
    fun reset() { followers = null }

    suspend fun load(tab: HomeTab, me: User, cursor: String?): PostPage {
        tab.listId?.let { return api.listTimeline(it, cursor) }
        return when (tab.id) {
            HomeTab.RECOMMENDED.id -> api.homeTimeline(cursor, ranked = true)
            HomeTab.FOLLOWING.id -> api.homeTimeline(cursor).let { p -> p.copy(items = p.items.filter { it.author.id != me.id }) }
            HomeTab.ALL.id -> api.search("since:$FIRST_DAY", "latest", cursor)
            HomeTab.NEWS.id -> api.withViewerState(api.news(cursor))
            HomeTab.RANDOM.id -> randomPage(cursor)
            HomeTab.FOLLOWERS.id -> followersPage(me, cursor)
            else -> api.homeTimeline(cursor)
        }
    }

    private suspend fun followersPage(me: User, cursor: String?): PostPage {
        val feed = followers?.takeIf { cursor != null && it.ownerId == me.id }
            ?: FollowersFeed(
                ownerId = me.id,
                handles = followerHandles(me.handle),
                fetch = { handle, c -> api.userPosts(handle, c) },
            ).also { followers = it }
        return feed.next()
    }

    private suspend fun followerHandles(handle: String): List<String> {
        val found = LinkedHashSet<String>()
        var cursor: String? = null
        repeat(5) {
            val page = api.userFollowers(handle, cursor)
            // ポストが無い人と、見られない非公開アカウントは取りに行かない
            page.items.filter { it.tweetCount > 0 && (!it.isProtected || it.following) }.mapTo(found) { it.handle }
            cursor = page.nextCursor
            if (cursor == null || found.size >= MAX_FOLLOWERS) return found.take(MAX_FOLLOWERS)
        }
        return found.take(MAX_FOLLOWERS)
    }

    /** 無作為に選んだ数日分の検索結果を混ぜる。終わりが無いので、続きの印は毎回変わる番号にする */
    private suspend fun randomPage(cursor: String?): PostPage = coroutineScope {
        val days = ChronoUnit.DAYS.between(FIRST_DAY, today()).coerceAtLeast(0)
        val items = List(RANDOM_DAYS) { FIRST_DAY.plusDays(random.nextLong(days + 1)) }.distinct().map { day ->
            val tab = if (random.nextBoolean()) "latest" else "top"
            async { api.search("since:$day until:${day.plusDays(1)}", tab).items }
        }.awaitAll().flatten().distinctBy { it.id }.shuffled(random)
        PostPage(items, nextCursor = ((cursor?.toIntOrNull() ?: 0) + 1).toString())
    }

    private companion object {
        /** northが始まった頃の日付。検索の「since:」に使い、すべてのポストを対象にする */
        val FIRST_DAY: LocalDate = LocalDate.of(2026, 8, 18)
        const val RANDOM_DAYS = 3
        /** 1人につき1回の通信が要るので、公式APIの回数制限(15分900回)に収まる人数にする */
        const val MAX_FOLLOWERS = 40
    }
}

/** 複数ユーザーのポストを、新しい順に1本へまとめる。手持ちが尽きた人の分だけ続きを取りに行く。 */
internal class FollowersFeed(
    val ownerId: String,
    handles: List<String>,
    private val pageSize: Int = 20,
    private val fetch: suspend (handle: String, cursor: String?) -> PostPage,
) {
    private class Source(val handle: String) {
        val buffer = ArrayDeque<Post>()
        var cursor: String? = null
        var started = false
        val exhausted get() = started && cursor == null && buffer.isEmpty()
        val needsFetch get() = buffer.isEmpty() && (!started || cursor != null)
    }

    private val sources = handles.map(::Source)
    private var pageNumber = 0

    suspend fun next(): PostPage {
        val out = ArrayList<Post>(pageSize)
        while (out.size < pageSize) {
            fill()
            // createdAt は UTC ISO8601 なので、文字列のまま比べれば時刻順になる
            val newest = sources.filter { it.buffer.isNotEmpty() }.maxByOrNull { it.buffer.first().createdAt } ?: break
            out.add(newest.buffer.removeFirst())
        }
        val more = sources.any { !it.exhausted }
        return PostPage(out.distinctBy { it.id }, if (more) (++pageNumber).toString() else null)
    }

    private suspend fun fill() = coroutineScope {
        val gate = Semaphore(6)
        sources.filter { it.needsFetch }.map { s ->
            async {
                gate.withPermit {
                    val page = try {
                        fetch(s.handle, s.cursor)
                    } catch (e: ApiException) {
                        // 途中で非公開・削除・ブロックになった人だけを飛ばし、回数制限などは呼び出し側へ伝える
                        if (e.status != 403 && e.status != 404) throw e
                        PostPage(emptyList())
                    }
                    s.started = true
                    s.cursor = page.nextCursor
                    s.buffer.addAll(page.items.sortedByDescending { it.createdAt })
                }
            }
        }.awaitAll()
        Unit
    }
}

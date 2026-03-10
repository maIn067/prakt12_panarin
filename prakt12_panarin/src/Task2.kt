
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.*

suspend fun main() {
    val scanner = Scanner(System.`in`)

    print("Имя пользователя GitHub: ")
    val username = scanner.nextLine().trim()

    print("Токен или пароль: ")
    val token = scanner.nextLine().trim()

    println("Выберите режим:")
    println("1. БЛОКИРОВКА (интерфейс зависнет)")
    println("2. Обычный режим")
    print("Ваш выбор: ")
    val mode = scanner.nextLine().trim()

    val isBlockingMode = mode == "1"

    print("Введите название организации (например, jetbrains): ")
    val organization = scanner.nextLine().trim()

    if (username.isEmpty() || token.isEmpty() || organization.isEmpty()) {
        println("Ошибка: все поля должны быть заполнены")
        return
    }

    println()
    println("Загрузка участников организации $organization...")
    if (isBlockingMode) {
        println("Включен режим БЛОКИРОВКА - программа может зависнуть")
    }
    println()

    try {
        val members = fetchMembersWithRepos(username, token, organization, isBlockingMode)

        println("Участники организации $organization (отсортировано по количеству репозиториев):")
        println()

        members.sortedByDescending { it.second }.forEachIndexed { index, (login, repoCount) ->
            println("${index + 1}. $login - $repoCount репозиториев")
        }

        println()
        println("Всего участников: ${members.size}")

    } catch (e: Exception) {
        println("Ошибка: ${e.message}")
    }
}

suspend fun fetchMembersWithRepos(
    username: String,
    token: String,
    organization: String,
    isBlockingMode: Boolean
): List<Pair<String, Int>> = withContext(Dispatchers.IO) {

    val members = mutableListOf<String>()
    var page = 1

    while (true) {
        val membersUrl = "https://api.github.com/orgs/$organization/members?per_page=100&page=$page"
        val membersResponse = makeGitHubRequest(membersUrl, username, token)

        if (membersResponse.isEmpty()) break

        val memberLogins = extractLogins(membersResponse)
        if (memberLogins.isEmpty()) break

        members.addAll(memberLogins)
        page++
    }
    members.map { login ->
        val reposUrl = "https://api.github.com/users/$login/repos?per_page=1"
        val reposResponse = makeGitHubRequest(reposUrl, username, token)


        if (isBlockingMode) {
            Thread.sleep(200)
        }

        val repoCount = extractRepoCount(reposResponse)
        login to repoCount
    }
}
fun makeGitHubRequest(urlString: String, username: String, token: String): String {
    val url = URL(urlString)
    val connection = url.openConnection() as HttpURLConnection

    try {
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/vnd.github.v3+json")

        val auth = "$username:$token"
        val encodedAuth = Base64.getEncoder().encodeToString(auth.toByteArray())
        connection.setRequestProperty("Authorization", "Basic $encodedAuth")

        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        val responseCode = connection.responseCode
        return when (responseCode) {
            HttpURLConnection.HTTP_OK -> connection.inputStream.bufferedReader().readText()
            HttpURLConnection.HTTP_UNAUTHORIZED -> throw IOException("Ошибка авторизации. Проверьте имя пользователя и токен.")
            HttpURLConnection.HTTP_FORBIDDEN -> throw IOException("Доступ запрещен. Возможно, достигнут лимит запросов.")
            HttpURLConnection.HTTP_NOT_FOUND -> throw IOException("Организация $urlString не найдена.")
            else -> throw IOException("Ошибка HTTP $responseCode")
        }
    } finally {
        connection.disconnect()
    }
}
fun extractLogins(jsonResponse: String): List<String> {
    val logins = mutableListOf<String>()
    val regex = "\"login\"\\s*:\\s*\"([^\"]+)\"".toRegex()
    regex.findAll(jsonResponse).forEach { match ->
        logins.add(match.groupValues[1])
    }
    return logins
}
fun extractRepoCount(jsonResponse: String): Int {
    return try {
        if (jsonResponse.startsWith("[")) {
            // Если это массив репозиториев
            val regex = "\"id\"\\s*:\\s*(\\d+)".toRegex()
            regex.findAll(jsonResponse).count()
        } else {
            // Если это страница пользователя
            val regex = "\"public_repos\"\\s*:\\s*(\\d+)".toRegex()
            val match = regex.find(jsonResponse)
            match?.groupValues?.get(1)?.toInt() ?: 0
        }
    } catch (e: Exception) {
        0
    }
}
//Задание 1
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.system.measureTimeMillis

suspend fun getData1(): String{
    delay(2000)
    return "Данные с функции 1"
}

suspend fun getData2(): String{
    delay(1400)
    return "Данные с функции 2"
}

suspend fun getData3(): String{
    delay(2500)
    return "Данные с функции 3"
}

suspend fun getData4(): String{
    delay(1000)
    return "Данные с функции 4"
}

fun main() = runBlocking {
    try {
        println("Введите количество функций для параллельного получения данных: ")
        val n = readln().toInt()

        if (n < 1 || n > 4) {
            println("Введите число от 1 до 4")
            return@runBlocking
        }
        println("Параллельные функции запущены")
        val time = measureTimeMillis {
            val result = when (n) {
                1 -> {
                    val deferred = async {
                        getData1()
                    }
                    listOf(deferred.await())

                }

                2 -> {
                    val deferred1 = async { getData1() }
                    val deferred2 = async { getData2() }
                    listOf(deferred1.await(), deferred2.await())


                }

                3 -> {
                    val deferred1 = async { getData1() }
                    val deferred2 = async { getData2() }
                    val deferred3 = async { getData3() }
                    listOf(deferred1.await(), deferred2.await(), deferred3.await())
                }

                else -> {
                    val deferred1 = async { getData1() }
                    val deferred2 = async { getData2() }
                    val deferred3 = async { getData3() }
                    val deferred4 = async { getData3() }
                    listOf(deferred1.await(), deferred2.await(), deferred3.await(), deferred4.await())
                }


            }
            println("Получение данных функций")
            result.forEachIndexed{index, data ->
                println("Функция ${index + 1}: $data")
            }

            val comb = result.joinToString { " | " }
            println("Результат: $comb")
        }
        println("Время выполнения: ${time} миллисекунд")



    }catch (e: NumberFormatException){
        println("Ошибка")
    }
}
package com.znaky.core.model

/** The Ukrainian noun form after [n]: «1 пункт», «3 пункти», «12 пунктів», «21 пункт». */
fun pluralForm(n: Int, one: String, few: String, many: String): String = when {
    n % 100 in 11..14 -> many
    n % 10 == 1 -> one
    n % 10 in 2..4 -> few
    else -> many
}

/** «1 питання», «22 питання», «25 питань». */
fun questionsCount(n: Int): String = "$n ${pluralForm(n, "питання", "питання", "питань")}"

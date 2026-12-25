package com.znaky.feature.car

import androidx.compose.runtime.Immutable

internal enum class SceneKind { BRAKES, ABS, STOPPING, REGEN, CHARGING, HIGH_VOLTAGE }

@Immutable
internal data class TopicStep(
    val title: String,
    val text: String,
    val scene: SceneKind,
    val note: String? = null,
    val warning: String? = null,
    /** Two coloured facts shown under the text, as in the regen card. */
    val facts: List<Pair<String, String>> = emptyList(),
)

@Immutable
internal data class CarTopic(
    val id: String,
    val title: String,
    val group: String,
    val steps: List<TopicStep>,
    /** Vehicles of «Будова» that show the topic. */
    val kinds: Set<String>,
    /** Exam topic to practise after reading, if any. */
    val examTopicId: String? = "vh-01",
)

internal val carTopics: Map<String, CarTopic> = listOf(
    CarTopic(
        id = "brakes", title = "Гальмування: ABS і гальмівний шлях", group = "Гальма і ABS", kinds = setOf("ice", "ev"),
        steps = listOf(
            TopicStep(
                "Що відбувається після натискання на педаль",
                "Педаль тисне на поршень, і гальмівна рідина передає зусилля до кожного колеса. Там колодки стискають диск, тертя перетворює рух на тепло, і авто сповільнюється.",
                SceneKind.BRAKES,
                warning = "Педаль м’яка або провалюється: рух слід припинити. З такою несправністю їхати заборонено.",
            ),
            TopicStep(
                "ABS не дає колесам заблокуватись",
                "Коли колесо от-от піде в юз, ABS на мить послаблює тиск і знову підтискає колодки, багато разів за секунду. Колесо продовжує обертатися, і керованість під час гальмування зберігається.",
                SceneKind.ABS,
                note = "Під час екстреного гальмування педаль тиснуть сильно й не відпускають. Вібрація і тріск під ногою означають, що ABS працює.",
            ),
            TopicStep(
                "Гальмівний шлях залежить від дороги",
                "На мокрому асфальті авто зупиняється помітно довше, ніж на сухому, а на льоду шлях зростає в рази. ABS допомагає зберегти керованість, але не скорочує шлях на льоду.",
                SceneKind.STOPPING,
                note = "У дощ і мороз дистанцію збільшують.",
            ),
        ),
    ),
    CarTopic(
        id = "regen", title = "Рекуперація, зарядка, висока напруга", group = "Електромобіль", kinds = setOf("ev"),
        steps = listOf(
            TopicStep(
                "Рекуперація: мотор стає генератором",
                "Коли педаль «газу» відпущено, мотор працює як генератор: він сповільнює колеса та повертає частину енергії в батарею.",
                SceneKind.REGEN,
                note = "На слизькій дорозі сильна рекуперація може зірвати ведучі колеса в ковзання. Узимку доцільно обирати слабший рівень.",
                facts = listOf("РОЗГІН" to "Батарея → мотор", "ВІДПУСКАННЯ ПЕДАЛІ" to "Мотор → батарея"),
            ),
            TopicStep(
                "Зарядка: повільна і швидка",
                "Удома та на звичайних станціях заряджають змінним струмом через роз’єм Type 2, на це йде кілька годин. Швидкі станції дають постійний струм через CCS2: від 20 до 80% приблизно за пів години.",
                SceneKind.CHARGING,
                facts = listOf("AC · TYPE 2" to "Удома, 4–8 год", "DC · CCS2" to "Траса, ~30 хв"),
            ),
            TopicStep(
                "Висока напруга",
                "Помаранчеві кабелі й батарея працюють під високою напругою. Обслуговувати їх може лише фахівець.",
                SceneKind.HIGH_VOLTAGE,
                warning = "Після ДТП не торкатися помаранчевих кабелів і пошкодженої батареї. Рятувальників слід попередити, що це електромобіль.",
            ),
        ),
    ),
).associateBy { it.id }

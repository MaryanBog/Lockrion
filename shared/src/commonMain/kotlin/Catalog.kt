package com.lockrion.app

data class Project(val id: String, val name: String, val tagline: String, val description: String,
                   val packageName: String? = null) {
    val link: String get() = packageName?.let { "https://play.google.com/store/apps/details?id=$it" }
        ?: "https://lockrion.itch.io/hullhaven"
}

data class Entry(val key: String, val project: String, val date: String, val title: String, val body: String)
fun projects(ru: Boolean): List<Project> {
    fun t(en: String, russian: String) = if (ru) russian else en
    return listOf(
        Project("hullhaven","Hullhaven",t("Turn-based space strategy","Пошаговая космическая стратегия"),
            t("Customize your shuttle, explore Glasswater Valley and fight tactical battles on a hex grid. The Windows beta includes a tutorial and training battles.",
              "Улучшай шаттл, осваивай долину Glasswater и веди бои на гексагональном поле. В бета-версии для Windows есть обучение и тренировочные бои.")),
        Project("corekit","CoreKit",t("Clock, calculator and notes","Часы, калькулятор и заметки"),
            t("Set an alarm, compare city times, calculate a discount or save a checklist. Arrange your tools on a personal dashboard.",
              "Ставь будильники, сравнивай время в городах, рассчитывай скидки и сохраняй списки дел. Расположи инструменты на свой вкус."),"com.lockrion.corekit"),
        Project("cleankit","CleanKit",t("Screen, voice and video","Запись экрана, звука и видео"),
            t("Record your screen or a voice memo. Extract a soundtrack from a clip or remove its audio before sharing.",
              "Записывай экран и голосовые заметки. Извлекай звуковую дорожку из ролика или убирай звук перед отправкой."),"com.lockrion.cleanrec"),
        Project("skirmish","Skirmish",t("A collection of card games","Коллекция карточных игр"),
            t("Play a round of Durak or Bridge, or take your time with a game of Solitaire.",
              "Сыграй партию в Дурака или Бридж либо разложи пасьянс в своём темпе."),"com.hullhaven.skirmish"),
        Project("onlysex","OnlySex",t("Offline party game","Игра для компании"),
            t("Play solo, as a couple or with three players. Choose a deck and take turns drawing cards on one device.",
              "Играй один, вдвоём или втроём. Выберите колоду и по очереди открывайте карточки на одном устройстве."),"com.onlysex.app")
    )
}

fun journal(ru: Boolean): List<Entry> {
    fun t(en: String, russian: String) = if (ru) russian else en
    return listOf(
        Entry("clean-300","cleankit","2026-12-25",t("Preparing CleanKit 3.0","Подготовка CleanKit 3.0"),
            t("Build 14 is prepared for release. In the audio tools, you can separate a soundtrack from video and use it on its own.",
              "Подготовили к выпуску сборку 14. В разделе работы со звуком можно отделить аудиодорожку от видео и использовать её отдельно.")),
        Entry("core-102","corekit","2026-12-24",t("CoreKit 1.0.2 for Android","CoreKit 1.0.2 для Android"),
            t("This build focuses on optimizing the Android release. Try pinning a checklist in Notepad to keep it near the top.",
              "В этой версии оптимизировали сборку для Android. Совет: закрепи список дел в блокноте, чтобы он оставался вверху.")),
        Entry("hull-106","hullhaven","2026-12-23",t("Explore Glasswater Valley","Исследуй долину Glasswater"),
            t("Public beta 1.0.6 includes one playable map. Start with training battles to try squad combinations before entering the sector.",
              "В публичной бете 1.0.6 доступна одна карта. Начни с тренировочного боя, чтобы проверить разные составы отряда перед выходом в сектор."))
    )
}

fun toggle(values: Set<String>, key: String) = if (key in values) values - key else values + key
fun visible(items: List<Project>, favorites: Set<String>, onlySaved: Boolean) =
    items.filter { !onlySaved || it.id in favorites }

package com.sladamos.scanner

enum class AppModule(val title: Int, val page: AppPage) {
    BOOKS(R.string.books, AppPage.BOOKS),
    FINANCE(R.string.finance, AppPage.FINANCE),
    ORGANIZER(R.string.organizer, AppPage.ORGANIZER),
}

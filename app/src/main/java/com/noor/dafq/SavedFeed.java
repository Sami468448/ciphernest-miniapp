package com.noor.dafq;

final class SavedFeed extends Feed {
    @Override
    Page load(String cursor) {
        Page page = new Page();
        page.items.addAll(Store.savedList());
        if (page.items.isEmpty()) page.notice = "اضغط مرتين على أي عمل أو على زر القلب ليُحفظ هنا ويبقى معك.";
        return page;
    }
}

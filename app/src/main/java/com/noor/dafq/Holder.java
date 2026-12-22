package com.noor.dafq;

import java.util.ArrayList;
import java.util.List;

final class Holder {
    private static List<Art> list = new ArrayList<>();

    static void put(List<Art> items) {
        list = new ArrayList<>(items);
    }

    static List<Art> take() {
        return list;
    }
}

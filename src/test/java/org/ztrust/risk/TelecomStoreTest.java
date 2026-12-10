package org.ztrust.risk;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import org.ztrust.risk.api.TelecomStore;

class TelecomStoreTest {

    @Test
    void seedsAndMutates() {
        var store = new TelecomStore();
        assertEquals(3, store.nodesCount());
        assertFalse(store.slices().isEmpty());
        assertFalse(store.diameterPeers().isEmpty());

        store.addNode("upf-2", "UPF");
        assertEquals(4, store.nodesCount());

        var call = store.startCall("ue-1", "ue-2");
        assertTrue(call.get("id").toString().startsWith("call-"));
        assertEquals(1, store.activeCalls());

        store.sendMessage("telemetry", "{\"x\":1}");
        assertEquals(1, store.messagesCount());
    }
}

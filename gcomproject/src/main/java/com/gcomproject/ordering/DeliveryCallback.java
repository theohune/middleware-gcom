package com.gcomproject.ordering;

import com.gcomproject.core.data.Message;

public interface DeliveryCallback {
    void onMessageReady(Message message);
}

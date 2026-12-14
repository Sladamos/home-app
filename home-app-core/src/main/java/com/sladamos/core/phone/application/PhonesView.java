package com.sladamos.core.phone.application;

import java.util.List;

public record PhonesView(boolean available, String phoneAppUrl, List<PhoneView> phones) {}

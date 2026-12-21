package com.sladamos.flat.application.sharing;

import com.sladamos.flat.domain.person.PersonName;

public record ConnectCommand(String code, PersonName name) {}

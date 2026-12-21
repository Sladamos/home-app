package com.sladamos.flat.application.sharing;

public interface InvitationCodes {

    String write(SharedDatabaseAddress address);

    SharedDatabaseAddress read(String code);
}

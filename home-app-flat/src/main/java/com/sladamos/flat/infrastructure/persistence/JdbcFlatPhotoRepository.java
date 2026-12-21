package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.photo.FlatPhoto;
import com.sladamos.flat.domain.photo.FlatPhotoContent;
import com.sladamos.flat.domain.photo.FlatPhotoId;
import com.sladamos.flat.domain.photo.FlatPhotoKind;
import com.sladamos.flat.domain.photo.FlatPhotoPurpose;
import com.sladamos.flat.domain.photo.FlatPhotoRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcFlatPhotoRepository implements FlatPhotoRepository {

    private final JdbcClient jdbcClient;

    public JdbcFlatPhotoRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<FlatPhoto> gallery() {
        return jdbcClient
                .sql("SELECT id, flat_id FROM flat.photo WHERE purpose = 'GALLERY' ORDER BY entry_number")
                .query((row, position) -> galleryPhotoOf(row))
                .list();
    }

    @Override
    public int galleryCount(FlatId flatId) {
        return jdbcClient
                .sql("SELECT COUNT(*) FROM flat.photo WHERE purpose = 'GALLERY' AND flat_id = :flat")
                .param("flat", flatId.value())
                .query(Integer.class)
                .single();
    }

    @Override
    public Optional<FlatPhotoContent> contentOf(FlatPhotoId id) {
        return jdbcClient
                .sql("SELECT kind, content FROM flat.photo WHERE id = :id")
                .param("id", id.value())
                .query((row, position) -> contentOf(row))
                .optional();
    }

    @Override
    public void add(FlatPhoto photo, FlatPhotoContent content) {
        jdbcClient
                .sql("INSERT INTO flat.photo (id, flat_id, purpose, kind, content)"
                        + " VALUES (:id, :flat, :purpose, :kind, :content)")
                .param("id", photo.id().value())
                .param("flat", photo.flatId().value())
                .param("purpose", photo.purpose().name())
                .param("kind", content.kind().name())
                .param("content", content.bytes())
                .update();
    }

    @Override
    public void remove(FlatPhotoId id) {
        jdbcClient
                .sql("DELETE FROM flat.photo WHERE id = :id")
                .param("id", id.value())
                .update();
    }

    @Override
    public void removeFloorPlansOf(FlatId flatId) {
        jdbcClient
                .sql("DELETE FROM flat.photo WHERE purpose = 'FLOOR_PLAN' AND flat_id = :flat")
                .param("flat", flatId.value())
                .update();
    }

    private FlatPhoto galleryPhotoOf(ResultSet row) throws SQLException {
        FlatPhotoId id = new FlatPhotoId(row.getObject("id", UUID.class));
        FlatId flatId = new FlatId(row.getObject("flat_id", UUID.class));
        return new FlatPhoto(id, flatId, FlatPhotoPurpose.GALLERY);
    }

    private FlatPhotoContent contentOf(ResultSet row) throws SQLException {
        FlatPhotoKind kind = FlatPhotoKind.valueOf(row.getString("kind"));
        return new FlatPhotoContent(kind, row.getBytes("content"));
    }
}

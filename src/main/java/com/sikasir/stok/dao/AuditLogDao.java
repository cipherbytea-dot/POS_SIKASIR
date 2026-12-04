package com.sikasir.stok.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;

import com.sikasir.stok.model.AuditLog;

/**
 * DAO tabel audit_log. Append-only: tidak ada metode UPDATE/DELETE —
 * jejak audit tidak pernah diubah atau dihapus.
 */
public class AuditLogDao {

    private final Connection koneksi;

    public AuditLogDao(Connection koneksi) {
        this.koneksi = koneksi;
    }

    public long insert(AuditLog log) {
        return Sqls.insertReturningId(koneksi,
                "INSERT INTO audit_log (waktu, user_id, aksi, entitas, entitas_id, detail) VALUES (?, ?, ?, ?, ?, ?)",
                ps -> {
                    ps.setString(1, log.getWaktu());
                    if (log.getUserId() == null) {
                        ps.setNull(2, Types.BIGINT);
                    } else {
                        ps.setLong(2, log.getUserId());
                    }
                    ps.setString(3, log.getAksi());
                    ps.setString(4, log.getEntitas());
                    if (log.getEntitasId() == null) {
                        ps.setNull(5, Types.BIGINT);
                    } else {
                        ps.setLong(5, log.getEntitasId());
                    }
                    ps.setString(6, log.getDetail());
                },
                "insert audit_log");
    }

    public List<AuditLog> terbaru(int batas) {
        return Sqls.query(koneksi, "SELECT * FROM audit_log ORDER BY id DESC LIMIT ?",
                ps -> ps.setInt(1, batas),
                AuditLogDao::dariResultSet, "membaca audit log terbaru");
    }

    private static AuditLog dariResultSet(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setId(rs.getLong("id"));
        log.setWaktu(rs.getString("waktu"));
        log.setUserId(Sqls.longOrNull(rs, "user_id"));
        log.setAksi(rs.getString("aksi"));
        log.setEntitas(rs.getString("entitas"));
        log.setEntitasId(Sqls.longOrNull(rs, "entitas_id"));
        log.setDetail(rs.getString("detail"));
        return log;
    }
}

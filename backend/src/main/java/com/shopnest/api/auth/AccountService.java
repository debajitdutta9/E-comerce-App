package com.shopnest.api.auth;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {

    private final JdbcTemplate jdbcTemplate;

    public AccountService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public List<AddressView> listAddresses(long userId) {
        return jdbcTemplate.query("""
                SELECT id, label, recipient_name, phone, line1, line2, city, state,
                       postal_code, country, is_default
                FROM addresses
                WHERE user_id = ?
                ORDER BY is_default DESC, id
                """,
                (result, rowNumber) -> new AddressView(
                        result.getLong("id"),
                        result.getString("label"),
                        result.getString("recipient_name"),
                        result.getString("phone"),
                        result.getString("line1"),
                        result.getString("line2"),
                        result.getString("city"),
                        result.getString("state"),
                        result.getString("postal_code"),
                        result.getString("country"),
                        result.getBoolean("is_default")),
                userId);
    }

    @Transactional
    public AddressView addAddress(long userId, AddressRequest request) {
        if (request.defaultAddress()) {
            jdbcTemplate.update("UPDATE addresses SET is_default = FALSE WHERE user_id = ?", userId);
        }
        KeyHolder keyHolder = new GeneratedKeyHolder();
        PreparedStatementCreator insert = connection -> {
            var statement = connection.prepareStatement("""
                    INSERT INTO addresses
                        (user_id, label, recipient_name, phone, line1, line2, city, state,
                         postal_code, country, is_default)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, new String[] {"id"});
            statement.setLong(1, userId);
            statement.setString(2, request.label());
            statement.setString(3, request.recipientName());
            statement.setString(4, request.phone());
            statement.setString(5, request.line1());
            statement.setString(6, request.line2());
            statement.setString(7, request.city());
            statement.setString(8, request.state());
            statement.setString(9, request.postalCode());
            statement.setString(10, request.country());
            statement.setBoolean(11, request.defaultAddress());
            return statement;
        };
        jdbcTemplate.update(insert, keyHolder);
        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("The database did not return an ID for the saved address.");
        }
        long id = generatedId.longValue();
        return listAddresses(userId).stream().filter(address -> address.id() == id).findFirst().orElseThrow();
    }

    @Transactional
    public AddressView updateAddress(long userId, long addressId, AddressRequest request) {
        Integer addressCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM addresses WHERE id = ? AND user_id = ?",
                Integer.class,
                addressId,
                userId);
        if (addressCount == null || addressCount == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found.");
        }
        if (request.defaultAddress()) {
            jdbcTemplate.update("UPDATE addresses SET is_default = FALSE WHERE user_id = ?", userId);
        }
        int updated = jdbcTemplate.update("""
                UPDATE addresses
                SET label = ?, recipient_name = ?, phone = ?, line1 = ?, line2 = ?, city = ?,
                    state = ?, postal_code = ?, country = ?, is_default = ?
                WHERE id = ? AND user_id = ?
                """,
                request.label(), request.recipientName(), request.phone(), request.line1(), request.line2(),
                request.city(), request.state(), request.postalCode(), request.country(),
                request.defaultAddress(), addressId, userId);
        if (updated == 0) throw new IllegalStateException("The saved address could not be updated.");
        return listAddresses(userId).stream().filter(address -> address.id() == addressId).findFirst().orElseThrow();
    }

    @Transactional
    public List<AddressView> deleteAddress(long userId, long addressId) {
        Integer linkedOrders = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM orders WHERE address_id = ? AND user_id = ?",
                Integer.class,
                addressId,
                userId);
        if (linkedOrders != null && linkedOrders > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An address used by an order cannot be removed.");
        }
        List<Boolean> defaults = jdbcTemplate.query("""
                SELECT is_default FROM addresses WHERE id = ? AND user_id = ?
                """,
                (result, rowNumber) -> result.getBoolean(1),
                addressId,
                userId);
        if (defaults.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not found.");
        jdbcTemplate.update("DELETE FROM addresses WHERE id = ? AND user_id = ?", addressId, userId);
        if (defaults.getFirst()) {
            List<Long> remaining = jdbcTemplate.queryForList(
                    "SELECT id FROM addresses WHERE user_id = ? ORDER BY id LIMIT 1",
                    Long.class,
                    userId);
            if (!remaining.isEmpty()) {
                jdbcTemplate.update("UPDATE addresses SET is_default = TRUE WHERE id = ?", remaining.getFirst());
            }
        }
        return listAddresses(userId);
    }

    public record AddressRequest(
            String label,
            String recipientName,
            String phone,
            String line1,
            String line2,
            String city,
            String state,
            String postalCode,
            String country,
            boolean defaultAddress) {}

    public record AddressView(
            long id,
            String label,
            String recipientName,
            String phone,
            String line1,
            String line2,
            String city,
            String state,
            String postalCode,
            String country,
            boolean defaultAddress) {}
}

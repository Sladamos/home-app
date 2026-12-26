package com.sladamos.finance.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

class FinanceApiClient {

    static final String CASH = "00000000-0000-4000-8000-000000000001";
    static final String FIRST_ACCOUNT = "00000000-0000-4000-8000-000000000002";

    private static final String API = "/api/finance";

    private final MockMvc mockMvc;

    FinanceApiClient(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    ResultActions read(String path) throws Exception {
        return mockMvc.perform(get(API + path));
    }

    ResultActions putJson(String path, String json) throws Exception {
        return mockMvc.perform(
                put(API + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    ResultActions patchJson(String path, String json) throws Exception {
        return mockMvc.perform(
                patch(API + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    ResultActions remove(String path) throws Exception {
        return mockMvc.perform(delete(API + path));
    }

    ResultActions restore(byte[] backup) throws Exception {
        return mockMvc.perform(put(API + "/backup")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(backup));
    }

    ResultActions inspect(byte[] backup) throws Exception {
        return mockMvc.perform(post(API + "/backup/summary")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .content(backup));
    }

    String account(String name, String type) {
        return "{\"name\":\"" + name + "\",\"icon\":\"bank\",\"type\":\"" + type + "\"}";
    }

    String addAccount(String name, String type) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/accounts/" + id, account(name, type)).andExpect(status().isCreated());
        return id;
    }

    String kindNamed(String name) throws Exception {
        String kinds = read("/kinds").andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        List<String> ids = JsonPath.read(kinds, "$[?(@.name == '" + name + "')].id");
        return ids.getFirst();
    }

    String operation(String title, String flow) {
        return "{\"date\":\"2026-12-09\",\"title\":\"" + title + "\",\"flow\":{" + flow + "}}";
    }

    String income(String title, long amount, String toAccount) {
        return operation(title, "\"type\":\"INCOME\",\"amount\":" + amount + ",\"toAccountId\":\"" + toAccount + "\"");
    }

    String transfer(long amount, String fromAccount, String toAccount) {
        return operation(
                "",
                "\"type\":\"TRANSFER\",\"amount\":" + amount + ",\"fromAccountId\":\"" + fromAccount
                        + "\",\"toAccountId\":\"" + toAccount + "\"");
    }

    String expense(String fromAccount, String parts) {
        return operation(
                "Zakupy", "\"type\":\"EXPENSE\",\"fromAccountId\":\"" + fromAccount + "\",\"parts\":[" + parts + "]");
    }

    String lent(long amount, String person, String fromAccount) {
        return operation(
                "",
                "\"type\":\"LENT\",\"amount\":" + amount + ",\"person\":\"" + person
                        + "\",\"dueDate\":\"2026-12-20\",\"fromAccountId\":\"" + fromAccount + "\"");
    }

    String borrowed(long amount, String person, String toAccount) {
        return operation(
                "Bilety",
                "\"type\":\"BORROWED\",\"amount\":" + amount + ",\"person\":\"" + person + "\",\"toAccountId\":\""
                        + toAccount + "\"");
    }

    String boughtForMe(String person, String parts) {
        return operation(
                "",
                "\"type\":\"BORROWED\",\"person\":\"" + person + "\",\"shop\":\"Rossmann\",\"parts\":[" + parts + "]");
    }

    String namedPart(String kindId, String name, long amount) {
        return "{\"kindId\":\"" + kindId + "\",\"purpose\":\"WANT\",\"name\":\"" + name + "\",\"amount\":" + amount
                + "}";
    }

    String returned(long amount, String debtId, String toAccount) {
        return operation(
                "",
                "\"type\":\"RETURNED\",\"amount\":" + amount + ",\"debtId\":\"" + debtId + "\",\"toAccountId\":\""
                        + toAccount + "\"");
    }

    String paidBack(long amount, String debtId, String fromAccount) {
        return operation(
                "",
                "\"type\":\"PAID_BACK\",\"amount\":" + amount + ",\"debtId\":\"" + debtId + "\",\"fromAccountId\":\""
                        + fromAccount + "\"");
    }

    String debtExpense(String debtId, String fromAccount, String parts) {
        return operation(
                "",
                "\"type\":\"EXPENSE\",\"debtId\":\"" + debtId + "\",\"fromAccountId\":\"" + fromAccount
                        + "\",\"parts\":[" + parts + "]");
    }

    String part(String kindId, long amount) {
        return "{\"kindId\":\"" + kindId + "\",\"purpose\":\"MUST\",\"amount\":" + amount + "}";
    }

    String assignment(String accountId, String purpose, long amount) {
        return "{\"accountId\":\"" + accountId + "\",\"purpose\":\"" + purpose + "\",\"amount\":" + amount
                + ",\"date\":\"2026-12-09\"}";
    }

    String addAssignment(String json) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/assignments/" + id, json).andExpect(status().isCreated());
        return id;
    }

    String refund(String expenseId, String toAccount, String parts) {
        return operation(
                "",
                "\"type\":\"REFUND\",\"expenseId\":\"" + expenseId + "\",\"toAccountId\":\"" + toAccount
                        + "\",\"parts\":[" + parts + "]");
    }

    String recurringExpense(String title, String kindId, LocalDate startDate) {
        return recurringExpense(title, kindId, startDate, startDate.getDayOfMonth());
    }

    String recurringExpense(String title, String kindId, LocalDate startDate, int dayOfMonth) {
        return "{\"title\":\"" + title + "\",\"amount\":5000,\"accountId\":\"" + FIRST_ACCOUNT + "\",\"kindId\":\""
                + kindId + "\",\"purpose\":\"MUST\",\"startDate\":\"" + startDate + "\",\"dayOfMonth\":" + dayOfMonth
                + "}";
    }

    String recurringIncome(String title, LocalDate startDate) {
        return "{\"title\":\"" + title + "\",\"amount\":1000000,\"accountId\":\"" + FIRST_ACCOUNT
                + "\",\"source\":\"SALARY\",\"startDate\":\"" + startDate + "\",\"dayOfMonth\":"
                + startDate.getDayOfMonth() + "}";
    }

    String expenseTemplate(String title, String kindId) {
        return "{\"title\":\"" + title + "\",\"shop\":\"Stołówka\",\"amount\":2800,\"accountId\":\"" + FIRST_ACCOUNT
                + "\",\"kindId\":\"" + kindId + "\",\"purpose\":\"MUST\"}";
    }

    String goal(String name, long target) {
        return "{\"name\":\"" + name + "\",\"target\":" + target
                + ",\"startDate\":\"2026-12-01\",\"deadline\":\"2027-12-01\"}";
    }

    String limits(Long want, String kindId, long amount) {
        return "{\"want\":" + want + ",\"kinds\":[{\"kindId\":\"" + kindId + "\",\"amount\":" + amount + "}]}";
    }

    String addOperation(String json) throws Exception {
        String id = UUID.randomUUID().toString();
        putJson("/operations/" + id, json).andExpect(status().isCreated());
        return id;
    }
}

package com.prototype.aml.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.prototype.aml.core.detection.DetectionEngine;
import com.prototype.aml.core.detection.DetectionSettings;
import com.prototype.aml.core.detection.Hit;
import com.prototype.aml.core.detection.Snapshot;
import com.prototype.aml.core.model.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** 웹 프로토타입이 같은 데이터로 낸 결과(expected.tsv)와 비교한다. */
class WebParityTest {
    @Test
    void 웹_화면과_같은_의심거래를_찾는다() throws IOException {
        List<Customer> customers = rows("customers").map(r -> new Customer(Long.parseLong(r[0]), r[1],
                CustomerType.valueOf(r[2]), num(r[3]), num(r[4]), num(r[5]), r[6].equals("-") ? null : LocalDate.parse(r[6]))).toList();
        List<Contract> contracts = rows("contracts").map(r -> new Contract(Long.parseLong(r[0]), Long.parseLong(r[1]),
                Product.valueOf(r[2]), LocalDate.parse(r[3]), r[4].equals("y"), r[5].equals("y"), ContractForm.valueOf(r[6]), num(r[7]))).toList();
        List<Txn> txns = rows("txns").map(r -> new Txn(Long.parseLong(r[0]), Long.parseLong(r[1]), TxnType.valueOf(r[2]),
                LocalDate.parse(r[3]), Long.parseLong(r[4]), r[5], Relation.valueOf(r[6]), r[7].equals("y"))).toList();
        List<WatchEntry> watch = rows("watch").map(r -> new WatchEntry(r[0], r[1])).toList();
        Snapshot s = Snapshot.of(customers, contracts, txns, watch);

        List<Hit> hits = Stream.concat(DetectionEngine.detectByCustomer(s, DetectionSettings.defaults()).stream(),
                DetectionEngine.detectByVendor(s, DetectionSettings.defaults()).stream()).toList();

        String actual = String.join("\n", new TreeSet<>(hits.stream().map(h -> String.join("\t", h.rule().name(),
                "" + h.contractId(), "" + h.amount(), new TreeSet<>(h.txnIds()).toString(), h.reason(), h.tradeOn().toString())).toList()));
        String expected = String.join("\n", new TreeSet<>(rows("expected").map(r -> String.join("\t", r)).toList()));
        assertEquals(expected, actual);
    }

    private static int num(String s) { return Integer.parseInt(s); }

    private static Stream<String[]> rows(String name) throws IOException {
        try (var in = new BufferedReader(new InputStreamReader(
                WebParityTest.class.getResourceAsStream("/web/" + name + ".tsv"), StandardCharsets.UTF_8))) {
            return in.lines().filter(l -> !l.isBlank()).map(l -> l.split("\t")).toList().stream();
        }
    }
}

package com.wallet.wallet;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.wallet.wallet.entity.Account;
import com.wallet.wallet.entity.AccountType;
import com.wallet.wallet.entity.TxType;
import com.wallet.wallet.entity.User;
import com.wallet.wallet.repository.AccountRepository;
import com.wallet.wallet.repository.UserRepository;
import com.wallet.wallet.service.LedgerService;
import com.wallet.wallet.service.LedgerVerificationService;
import com.wallet.wallet.service.TransferService;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:wallet_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
class ConcurrencyTest {

    @Autowired UserRepository users;
    @Autowired AccountRepository accounts;
    @Autowired LedgerService ledger;
    @Autowired TransferService transfers;
    @Autowired LedgerVerificationService verifier;

    record Wallet(Long userId, Long accountId) {}

    private Wallet newWallet(int funds) {
        User u = users.save(new User(UUID.randomUUID() + "@test.com", "x"));
        Account a = new Account();
        a.setUserId(u.getId());
        a.setType(AccountType.USER);
        a = accounts.save(a);
        if (funds > 0) {
            Account bank = accounts.findFirstByType(AccountType.SYSTEM).orElseThrow();
            ledger.post(TxType.TOPUP, bank.getId(), a.getId(), new BigDecimal(funds), "seed");
        }
        return new Wallet(u.getId(), a.getId());
    }

    private BigDecimal balance(Long accountId) {
        return accounts.findById(accountId).orElseThrow().getBalance();
    }

    /** Runs the task n times at the same moment. Returns how many ran without an exception. */
    private int runParallel(int n, IntConsumer task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(20);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        List<Future<Object>> futures = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            final int idx = i;
            futures.add(pool.submit(() -> {
                start.await();                       // all threads start together
                try {
                    task.accept(idx);
                    succeeded.incrementAndGet();
                } catch (Exception ignored) { }
                return null;
            }));
        }
        start.countDown();
        for (Future<Object> f : futures) f.get();
        pool.shutdown();
        return succeeded.get();
    }

    @Test
    void fiftyParallelTransfersNeverOverdraw() throws Exception {
        Wallet a = newWallet(100);
        Wallet b = newWallet(0);

        int ok = runParallel(50, i -> transfers.transfer(
                a.userId(), UUID.randomUUID().toString(), b.accountId(), new BigDecimal("10"), "t"));

        assertThat(ok).isEqualTo(10);                              // only 10 x 10 fits in 100
        assertThat(balance(a.accountId())).isEqualByComparingTo("0");
        assertThat(balance(b.accountId())).isEqualByComparingTo("100");
        assertThat(verifier.verify().get("ok")).isEqualTo(true);
    }

    @Test
    void sameKeySentTwentyTimesPaysOnlyOnce() throws Exception {
        Wallet a = newWallet(100);
        Wallet b = newWallet(0);
        String key = UUID.randomUUID().toString();

        runParallel(20, i -> transfers.transfer(
                a.userId(), key, b.accountId(), new BigDecimal("10"), "t"));

        assertThat(balance(a.accountId())).isEqualByComparingTo("90");   // paid once, not 20 times
        assertThat(balance(b.accountId())).isEqualByComparingTo("10");
        assertThat(verifier.verify().get("ok")).isEqualTo(true);
    }
    @Test
    void parallelTransfersCannotBreakDailyLimit() throws Exception {
        Wallet a = newWallet(20000);
        Wallet b = newWallet(0);

        int ok = runParallel(30, i -> transfers.transfer(
                a.userId(), UUID.randomUUID().toString(), b.accountId(), new BigDecimal("1000"), "t"));

        assertThat(ok).isEqualTo(10);
        assertThat(balance(b.accountId())).isEqualByComparingTo("10000");
    }

}
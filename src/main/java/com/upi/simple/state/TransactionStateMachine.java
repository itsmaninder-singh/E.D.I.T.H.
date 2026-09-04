package com.upi.simple.state;

import com.upi.simple.entity.Transaction;
import com.upi.simple.exception.IllegalStateTransitionException;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.upi.simple.state.TransactionState.*;

@Service
public class TransactionStateMachine {

    private static final Map<TransactionState, Set<TransactionState>> ALLOWED_TRANSITIONS =
            new EnumMap<>(TransactionState.class);

    static {
        ALLOWED_TRANSITIONS.put(CREATED, EnumSet.of(SIGNED));
        ALLOWED_TRANSITIONS.put(SIGNED, EnumSet.of(ENCRYPTED));
        ALLOWED_TRANSITIONS.put(ENCRYPTED, EnumSet.of(RELAYED));
        ALLOWED_TRANSITIONS.put(RELAYED, EnumSet.of(RECEIVED));
        ALLOWED_TRANSITIONS.put(RECEIVED, EnumSet.of(VERIFIED));
        ALLOWED_TRANSITIONS.put(VERIFIED, EnumSet.of(SETTLING));
        ALLOWED_TRANSITIONS.put(SETTLING, EnumSet.of(SUCCESS, FAILED));
        ALLOWED_TRANSITIONS.put(SUCCESS, EnumSet.of(REVERSED));
        // FAILED, REVERSED, EXPIRED are terminal — no outgoing transitions.
    }

    private static final Set<TransactionState> TERMINAL_STATES = EnumSet.of(SUCCESS, FAILED, REVERSED, EXPIRED);

    public void transition(Transaction transaction, TransactionState to) {
        TransactionState from = transaction.getStatus();
        Set<TransactionState> allowed = ALLOWED_TRANSITIONS.getOrDefault(from, Set.of());
        if (!allowed.contains(to)) {
            throw new IllegalStateTransitionException(from, to);
        }
        transaction.setStatus(to);
    }

    public void expire(Transaction transaction) {
        TransactionState from = transaction.getStatus();
        if (TERMINAL_STATES.contains(from)) {
            throw new IllegalStateTransitionException(from, EXPIRED);
        }
        transaction.setStatus(EXPIRED);
    }

    public boolean isTerminal(TransactionState state) {
        return TERMINAL_STATES.contains(state);
    }
}

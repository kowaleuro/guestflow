package pl.mkowalik.guestflow.auth.account.exceptions;
import pl.mkowalik.guestflow.globalExceptions.ConflictException;
public class AccountConflictException extends ConflictException{

    public AccountConflictException(String userName) {
        super(String.format("Account with userName: %s already exists.",userName));
    }
}

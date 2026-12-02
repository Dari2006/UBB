package repository;

import Domain.User;
import validator.UserValidator;
import validator.Validator;

public class UserRepository extends InMemoryRepository<Long, User> {

    public UserRepository(Validator<User> validator) {
        super(validator, User::getUsername);
    }
}

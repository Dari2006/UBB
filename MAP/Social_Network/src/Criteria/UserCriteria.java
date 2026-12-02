package Criteria;

import Domain.User;

import java.util.function.Predicate;

public class UserCriteria {
    public static Predicate<User> firstNameContains(String c){
        Predicate<User> p = user -> user.getFirstName().contains(c);
        return p;
    }

    public static Predicate<User> lastNameContains(String c){
        return user -> user.getLastName().contains(c);
    }

    public static Predicate<User> findByUsername(String username){
        return user -> user.getUsername().equals(username);
    }
}

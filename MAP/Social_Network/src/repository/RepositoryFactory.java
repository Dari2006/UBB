package repository;

import Domain.Entity;
import Domain.Friendship;
import Domain.User;
import repository.dbRepository.FriendshipDbRepository;
import repository.dbRepository.UserDbRepository;
import repository.fileRepository.FriendshipFileRepository;
import repository.fileRepository.UserFileRepository;
import validator.FriendshipValidator;
import validator.RepositoryException;
import validator.UserValidator;
import validator.Validator;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.function.Function;

public class RepositoryFactory {
    private Properties properties;
    Map<RepositoryType, Function<Validator<User>, Repository<Long, User>>> userRepoCreator;
    Map<RepositoryType, Function<Validator<Friendship>, Repository<Long, Friendship>>> friendshipRepoCreator;

    private void createCreators(){
        userRepoCreator = new HashMap<>();
        friendshipRepoCreator = new HashMap<>();

        userRepoCreator.put(RepositoryType.MEMORY, UserRepository::new);

        userRepoCreator.put(RepositoryType.FILE, validator -> new UserFileRepository(properties.getProperty("users.file"),
                (UserValidator) validator));

        userRepoCreator.put(RepositoryType.DATABASE, validator -> new UserDbRepository(validator,
                properties.getProperty("db.url"),
                properties.getProperty("db.password"),
                properties.getProperty("db.user")));


        friendshipRepoCreator.put(RepositoryType.MEMORY, FriendshipRepository::new);

        friendshipRepoCreator.put(RepositoryType.FILE, friendshipValidator -> {return new FriendshipFileRepository(
                properties.getProperty("friendships.file"), (FriendshipValidator) friendshipValidator);});

        friendshipRepoCreator.put(RepositoryType.DATABASE, friendshipValidator -> {return new FriendshipDbRepository(
                friendshipValidator,
                properties.getProperty("db.password"),
                properties.getProperty("db.user"),
                properties.getProperty("db.url"));});


    }

    public RepositoryFactory(Properties property) {
        this.properties = property;
        createCreators();
    }

    /**
     * method that creates a user repository
     * @param validator, user validator
     * @return new user repository dependingon repository type specified in config file
     */
    public Repository<Long, User> createUserRepository(UserValidator validator){
        try{
            String property = properties.getProperty("repository.type");
            RepositoryType type = RepositoryType.valueOf(property);

            return userRepoCreator.get(type).apply(validator);
        } catch (IllegalArgumentException e) {
            throw new RepositoryException("invalid repo type");
        }
    }

    /**
     * method that creates new friendship repository
     * @param validator, friendship validator
     * @return new friendship repository, based on specified type in config file
     */
    public Repository<Long, Friendship> createFriendshipRepository(FriendshipValidator validator){
        try{
            String property = properties.getProperty("repository.type");

            RepositoryType type =  RepositoryType.valueOf(property);

            return friendshipRepoCreator.get(type).apply(validator);
        } catch (IllegalArgumentException e) {
            throw new RepositoryException("invalid repo type");
        }

    }
}

package service;

import Criteria.UserCriteria;
import Domain.User;
import repository.Repository;
import repository.dbRepository.UserDbRepository;
import repository.dbRepository.PagingRepository;
import util.Page;
import util.Pageable;
import validator.ValidationException;
import validator.Validator;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public class UserService {

    private Repository<Long, User> repository;
    private Validator<User> validator;
    private Long nextId;


    public UserService(Repository<Long, User> repository, Validator<User> validator) {
        this.repository = repository;
        this.validator = validator;
        nextId = 1L;
    }

    private Long generateId(){
        Long max =  StreamSupport.stream(repository.getKeys().spliterator(), false).max(Long::compareTo).orElse(0L);

        return max + 1;
    }

    public void addUser(String firstName, String lastName, String username) {

        Iterable<User> users = repository.getAll();

        Stream<User> userStream = StreamSupport.stream(users.spliterator(), false);

        if(userStream.anyMatch(user -> user.getUsername().equals(username))){
            throw new ValidationException("username must be unique");
        }

        Validator<User> usernameValidator = user->{
            if(user.getUsername().contains(" ")){
                throw new ValidationException("username must not conatin spcaes");
            }
        };
        User user = null;
        if(repository instanceof UserDbRepository){
            user = new User(
                    //generateId(),
                    firstName,
                    lastName,
                    username
            );
        }
        else{
            user = new User(
                    generateId(),
                    firstName,
                    lastName,
                    username);
        }
        Validator<User> newValidator = validator.andThen(usernameValidator);

        newValidator.validate(user);
        repository.save(user);
    }

    public Iterable<User> getAllUsers() {
        return repository.getAll();
    }

    public Page<User> getUsersOnPage(Pageable pageable) {
        validatePageable(pageable);
        if (repository instanceof PagingRepository<?, ?> pagingRepository)
            return ((PagingRepository<Long, User>) pagingRepository).findAllOnPage(pageable);

        List<User> users = StreamSupport.stream(repository.getAll().spliterator(), false).toList();
        int start = Math.min(pageable.getPageNumber() * pageable.getPageSize(), users.size());
        int end = Math.min(start + pageable.getPageSize(), users.size());
        return new Page<>(users.subList(start, end), users.size());
    }

    private void validatePageable(Pageable pageable) {
        if (pageable == null || pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0)
            throw new IllegalArgumentException("page number must be >= 0 and page size must be > 0");
    }

    public Optional<User> getUserById(Long id) {
        return repository.findById(id);
    }

    public void deleteUser(Long id) {

        repository.delete(id);
    }

    public void updateUser(User user) {
        validator.validate(user);
        repository.update(user);
    }

    public List<User> FindByUsername(String username){
        return repository.findAll(UserCriteria.findByUsername(username));
    }
}

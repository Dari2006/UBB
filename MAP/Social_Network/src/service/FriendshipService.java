package service;

import Domain.Entity;
import Domain.Friendship;
import Domain.User;
import repository.Repository;
import repository.dbRepository.FriendshipDbRepository;
import repository.dbRepository.PagingRepository;
import util.Page;
import util.Pageable;
import validator.FriendshipValidator;
import validator.ServiceException;
import validator.Validator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

public class FriendshipService {

    private Repository<Long, Friendship> friendshipRepository;
    private Repository<Long, User> userRepository;
    private FriendshipValidator validator;
    private Long nextId;

    public FriendshipService(
            Repository<Long, Friendship> friendshipRepository,
            Repository<Long, User> userRepository,
            Validator<Friendship> validator) {

        this.friendshipRepository = friendshipRepository;
        this.userRepository = userRepository;
        this.validator = (FriendshipValidator) validator;
        nextId = 1L;
    }

    private Long generateId() {
        Iterable<Long> keys = friendshipRepository.getKeys();
        Long max = StreamSupport.stream(keys.spliterator(), false).max(Long::compareTo).orElse(0L);

        return max + 1;
    }

    public void addFriendship(Long user1Id, Long user2Id) {
        User user1 = userRepository.findById(user1Id).orElseThrow(() -> new ServiceException("user not found"));
        User user2 = userRepository.findById(user2Id).orElseThrow(() -> new ServiceException("user not found"));
        Friendship friendship = null;
        if(friendshipRepository instanceof FriendshipDbRepository){
            friendship = new Friendship(user1Id,
                    user2Id,
                    LocalDateTime.now());
        }
        else{
            friendship = new Friendship(
                    generateId(),
                    user1Id,
                    user2Id,
                    LocalDateTime.now()
            );
        }

        validator.validate(friendship);

        Stream<Friendship>  fStream  = StreamSupport.stream(friendshipRepository.getAll().spliterator(), false);

        if (fStream.anyMatch(friend ->
                (Objects.equals(friend.getUser1Id(), user1Id) &&
                        Objects.equals(friend.getUser2Id(), user2Id)) ||
                        (Objects.equals(friend.getUser1Id(), user2Id) &&
                                Objects.equals(friend.getUser2Id(), user1Id))
        )) {
            throw new IllegalArgumentException("These users are already friends");
        }


        friendshipRepository.save(friendship);

        user1.addFriend(user2Id);
        user2.addFriend(user1Id);

        userRepository.update(user1);
        userRepository.update(user2);
    }

    public Iterable<Friendship> getAllFriendships() {
        return friendshipRepository.getAll();
    }

    public void deleteFriendship(Long friendshipId) {

        Friendship friendship = friendshipRepository.findById(friendshipId).orElseThrow(() -> new ServiceException("user not found"));

        User user1 = userRepository.findById(friendship.getUser1Id()).orElseThrow(() -> new ServiceException("user not found"));
        User user2 = userRepository.findById(friendship.getUser2Id()).orElseThrow(() -> new ServiceException("user not found"));

        user1.removeFriend(user2.getId());
        user2.removeFriend(user1.getId());

        userRepository.update(user1);
        userRepository.update(user2);

        friendshipRepository.delete(friendshipId);
    }

    public void deleteFriendshipsForUser(Long userId) {
        List<Long> idsToDelete = new ArrayList<>();

        Stream<Friendship> friendshipStream = StreamSupport.stream(friendshipRepository.getAll().spliterator(), false);


        idsToDelete = friendshipStream.filter(friendship -> {
            return friendship.getUser1Id().equals(userId) || friendship.getUser2Id().equals(userId);})
                .map(Entity::getId)
                        .toList();


        idsToDelete.forEach(this::deleteFriendship);

    }

    public Iterable<Friendship> getAll(){
        return friendshipRepository.getAll();
    }

    public Page<Friendship> getFriendshipsOnPage(Pageable pageable) {
        if (pageable == null || pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0)
            throw new IllegalArgumentException("page number must be >= 0 and page size must be > 0");
        if (friendshipRepository instanceof PagingRepository<?, ?> pagingRepository)
            return ((PagingRepository<Long, Friendship>) pagingRepository).findAllOnPage(pageable);

        List<Friendship> friendships = StreamSupport.stream(friendshipRepository.getAll().spliterator(), false).toList();
        int start = Math.min(pageable.getPageNumber() * pageable.getPageSize(), friendships.size());
        int end = Math.min(start + pageable.getPageSize(), friendships.size());
        return new Page<>(friendships.subList(start, end), friendships.size());
    }

    public Page<User> getFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null)
            throw new IllegalArgumentException("userId must not be null");
        if (pageable == null || pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0)
            throw new IllegalArgumentException("page number must be >= 0 and page size must be > 0");

        userRepository.findById(userId)
                .orElseThrow(() -> new ServiceException("user not found"));

        if (friendshipRepository instanceof FriendshipDbRepository dbRepository)
            return dbRepository.findFriendsOnPage(userId, pageable);

        throw new UnsupportedOperationException("Friend pagination requires the database repository");
    }
}

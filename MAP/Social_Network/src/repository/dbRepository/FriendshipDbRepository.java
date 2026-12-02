package repository.dbRepository;

import Domain.Friendship;
import Domain.User;
import util.Page;
import util.Pageable;
import util.Sort;
import validator.RepositoryException;
import validator.Validator;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class FriendshipDbRepository implements PagingRepository<Long, Friendship> {
    private Validator<Friendship> validator;
    private String url;
    private String user;
    private String password;

    public FriendshipDbRepository(Validator<Friendship> validator, String password, String user, String url) {
        this.validator = validator;
        this.password = password;
        this.user = user;
        this.url = url;
    }

    @Override
    public Optional<Friendship> findById(Long id) {
        if (id == null)
            throw new IllegalArgumentException("id must be not null");

        String sql = "SELECT * FROM friendships WHERE id = ?";

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    Friendship friendship = new Friendship(
                            resultSet.getLong("id"),
                            resultSet.getLong("user1_id"),
                            resultSet.getLong("user2_id"),
                            resultSet.getTimestamp("friends_since").toLocalDateTime()
                    );
                    return Optional.of(friendship);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("find by id error: " + e.getMessage());
        }
    }


    @Override
    public Iterable<Friendship> getAll() {
        List<Friendship> friendships = new ArrayList<>();

        String sql = "SELECT * FROM friendships ORDER BY id";

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                Friendship friendship = new Friendship(
                        resultSet.getLong("id"),
                        resultSet.getLong("user1_id"),
                        resultSet.getLong("user2_id"),
                        resultSet.getTimestamp("friends_since").toLocalDateTime()
                );

                friendships.add(friendship);
            }

        } catch (SQLException e) {
            throw new RepositoryException("findAll error: " + e.getMessage());
        }

        return friendships;
    }


    @Override
    public void save(Friendship entity) {
        if (entity == null)
            throw new IllegalArgumentException("entity must be not null");
        validator.validate(entity);
        String sql = """
                INSERT INTO friendships
                (user1_id, user2_id, friends_since)
                VALUES (?, ?, ?)
                """;
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, entity.getUser1Id());
            statement.setLong(2, entity.getUser2Id());
            statement.setTimestamp(3, Timestamp.valueOf(entity.getFriendsSince()));
            statement.executeUpdate();
            try (ResultSet rs = statement.getGeneratedKeys()) {
                if (rs.next()) {
                    Long id = rs.getLong(1);
                    entity.setId(id);
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("save error: " + e.getMessage());
        }
    }

    @Override
    public void delete(Long id) {
        if (findById(id).isEmpty())
            throw new RepositoryException("friendship not found");

        String sql = "DELETE FROM friendships WHERE id = ?";

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, id);
            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RepositoryException("delete error: " + e.getMessage());
        }
    }


    @Override
    public void update(Friendship entity) {
        if (entity == null)
            throw new IllegalArgumentException("entity must be not null");

        if (findById(entity.getId()).isEmpty())
            throw new RepositoryException("friendship not found");

        validator.validate(entity);

        String sql = """
                UPDATE friendships
                SET user1_id = ?, user2_id = ?, friends_since = ?
                WHERE id = ?
                """;

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setLong(1, entity.getUser1Id());
            statement.setLong(2, entity.getUser2Id());
            statement.setTimestamp(3, Timestamp.valueOf(entity.getFriendsSince()));
            statement.setLong(4, entity.getId());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RepositoryException("update error: " + e.getMessage());
        }
    }


    @Override
    public Iterable<Long> getKeys() {
        List<Long> ids = new ArrayList<>();

        for (Friendship friendship : getAll()) {
            ids.add(friendship.getId());
        }

        return ids;
    }

    private int count(Connection connection) throws SQLException {
        String sql = "SELECT COUNT(*) AS count FROM friendships";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getInt("count") : 0;
        }
    }

    private List<Friendship> findAllOnPage(Connection connection, Pageable pageable, String orderBy)
            throws SQLException {
        List<Friendship> friendships = new ArrayList<>();
        String sql = "SELECT id, user1_id, user2_id, friends_since FROM friendships "
                + orderBy + " LIMIT ? OFFSET ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, pageable.getPageSize());
            statement.setInt(2, pageable.getPageSize() * pageable.getPageNumber());
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    friendships.add(new Friendship(
                            resultSet.getLong("id"),
                            resultSet.getLong("user1_id"),
                            resultSet.getLong("user2_id"),
                            resultSet.getTimestamp("friends_since").toLocalDateTime()));
                }
            }
        }
        return friendships;
    }

    @Override
    public Page<Friendship> findAllOnPage(Pageable pageable) {
        validatePageable(pageable);
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            int totalFriendships = count(connection);
            List<Friendship> friendships = totalFriendships == 0 ? new ArrayList<>()
                    : findAllOnPage(connection, pageable, "ORDER BY id");
            return new Page<>(friendships, totalFriendships);
        } catch (SQLException e) {
            throw new RepositoryException("Pagination failed: " + e.getMessage());
        }
    }

    @Override
    public Page<Friendship> findAllOnPage(Pageable pageable, Sort sort) {
        validatePageable(pageable);
        if (sort == null)
            throw new IllegalArgumentException("sort must not be null");
        String field = sort.field() == null ? "" : sort.field().trim().toLowerCase();
        String column = SORT_COLUMNS.get(field);
        if (column == null)
            throw new IllegalArgumentException("Cannot sort by: " + sort.field()
                    + ". Allowed: " + SORT_COLUMNS.keySet());

        String orderBy = "ORDER BY " + column + (sort.ascending() ? " ASC" : " DESC") + ", id ASC";
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            int totalFriendships = count(connection);
            List<Friendship> friendships = totalFriendships == 0 ? new ArrayList<>()
                    : findAllOnPage(connection, pageable, orderBy);
            return new Page<>(friendships, totalFriendships);
        } catch (SQLException e) {
            throw new RepositoryException("Sorted pagination failed: " + e.getMessage());
        }
    }

    /**
     * Returns one page of a user's friends. Page numbering starts at zero.
     */
    public Page<User> findFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null)
            throw new IllegalArgumentException("userId must not be null");
        validatePageable(pageable);

        String sql = """
                WITH matching_friends AS (
                    SELECT DISTINCT u.id, u.first_name, u.last_name, u.username
                    FROM friendships f
                    JOIN users u ON u.id = CASE
                        WHEN f.user1_id = ? THEN f.user2_id
                        ELSE f.user1_id
                    END
                    WHERE f.user1_id = ? OR f.user2_id = ?
                ), page AS (
                    SELECT * FROM matching_friends
                    ORDER BY id
                    LIMIT ? OFFSET ?
                ), total AS (
                    SELECT COUNT(*) AS total_count FROM matching_friends
                )
                SELECT page.id, page.first_name, page.last_name, page.username,
                       total.total_count
                FROM total LEFT JOIN page ON TRUE
                ORDER BY page.id
                """;

        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setLong(2, userId);
            statement.setLong(3, userId);
            statement.setInt(4, pageable.getPageSize());
            statement.setInt(5, pageable.getPageSize() * pageable.getPageNumber());

            List<User> friends = new ArrayList<>();
            int totalFriends = 0;
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    totalFriends = resultSet.getInt("total_count");
                    long friendId = resultSet.getLong("id");
                    if (!resultSet.wasNull()) {
                        User friend = new User(resultSet.getString("first_name"),
                                resultSet.getString("last_name"),
                                resultSet.getString("username"));
                        friend.setId(friendId);
                        friends.add(friend);
                    }
                }
            }
            return new Page<>(friends, totalFriends);
        } catch (SQLException e) {
            throw new RepositoryException("Could not load friends page: " + e.getMessage());
        }
    }

    private void validatePageable(Pageable pageable) {
        if (pageable == null || pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0)
            throw new IllegalArgumentException("page number must be >= 0 and page size must be > 0");
    }

    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "id", "id",
            "user1_id", "user1_id",
            "user2_id", "user2_id",
            "friends_since", "friends_since");
}

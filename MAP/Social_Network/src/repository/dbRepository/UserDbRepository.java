package repository.dbRepository;

import Domain.User;
import repository.Repository;
import util.Page;
import util.Pageable;
import util.Sort;
import validator.RepositoryException;
import validator.Validator;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import java.util.Map;

public class UserDbRepository implements PagingRepository<Long, User> {
    Validator<User> validator;
    String url;
    String user;
    String password;

    public UserDbRepository(Validator<User> valdiator, String url, String password, String user) {
        this.validator = valdiator;
        this.url = url;
        this.password = password;
        this.user = user;
    }

    @Override
    public Optional<User> findById(Long id) {
        if (id == null)
            throw new IllegalArgumentException("id must be not null");
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM users WHERE id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    User utilizator = new User(resultSet.getString("first_name"),
                            resultSet.getString("last_name"),
                            resultSet.getString("username"));
                    utilizator.setId(id);
                    return Optional.of(utilizator);
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("find by id error: " + e.getMessage());
        }

    }

    @Override
    public Iterable<User> getAll() {
        List<User> users = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement statement = connection.prepareStatement("SELECT * FROM users ORDER BY id");
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                Long id = resultSet.getLong("id");
                String firstName = resultSet.getString("first_name");
                String lastName = resultSet.getString("last_name");
                String userName = resultSet.getString("username");
                User utilizator = new User(firstName, lastName, userName);
                utilizator.setId(id);
                users.add(utilizator);
            }
        } catch (SQLException e) {
            throw new RepositoryException("findall error: " + e.getMessage());
        }
        return users;
    }


    @Override
    public void save(User entity) {
        if (entity == null)
            throw new IllegalArgumentException("entity must be not null");
        System.out.println(entity.getId() + "before saving");
        validator.validate(entity);

        //if (findById(entity.getId()).isPresent())
            //throw new RepositoryException("user already exists");
        String sql = "INSERT INTO users (first_name, last_name, username) VALUES (?, ?, ?)";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            //ps.setLong(1, entity.getId());
            ps.setString(1, entity.getFirstName());
            ps.setString(2, entity.getLastName());
            ps.setString(3, entity.getUsername());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    Long id = rs.getLong(1);
                    System.out.println(id);
                    entity.setId(id);
                }
            }

        } catch (SQLException e) {
            throw new RepositoryException("save error: " + e);
        }
    }


    @Override
    public void delete(Long id) {
        Optional<User> gasit = findById(id);
        if (gasit.isEmpty())
            throw new RepositoryException("user not found");
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = connection.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("delete error: " + e.getMessage());
        }
    }

    @Override
    public void update(User entity) {
        if (entity == null)
            throw new IllegalArgumentException("entity must be not null!");
        Optional<User> gasit = findById(entity.getId());
        if (gasit.isEmpty())
            throw new RepositoryException("user not found");
        validator.validate(entity);
        String sql = "UPDATE users SET first_name = ?, last_name = ?, username = ? WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(4, entity.getId());
            ps.setString(1, entity.getFirstName());
            ps.setString(2, entity.getLastName());
            ps.setString(3, entity.getUsername());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RepositoryException("update error: " + e.getMessage());
        }
    }

    @Override
    public Iterable<Long> getKeys() {
        List<Long> ids = new ArrayList<>();
        for(User user : getAll()) {
            ids.add(user.getId());
        }
        return ids;
    }


    /**
     * Get number of users
     * @param connection
     * @return
     * @throws SQLException
     */
    private int count(Connection connection) throws SQLException {
        String sql = "select count(*) as count from users";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {
            int totalNumberOfUsers = 0;
            if (result.next()) {
                totalNumberOfUsers = result.getInt("count");
            }
            return totalNumberOfUsers;
        }
    }




    private List<User> findAllOnPage(Connection connection, Pageable pageable, String orderBy) throws SQLException {
        List<User> users = new ArrayList<>();
        String sql = "SELECT id, first_name, last_name, username FROM users " + orderBy + " LIMIT ? OFFSET ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, pageable.getPageSize());
            statement.setInt(2, pageable.getPageSize() * pageable.getPageNumber());
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    User user = new User(resultSet.getString("first_name"),
                            resultSet.getString("last_name"), resultSet.getString("username"));
                    user.setId(resultSet.getLong("id"));
                    users.add(user);
                }
            }
        }
        return users;
    }

    @Override
    public Page<User> findAllOnPage(Pageable pageable) {
        validatePageable(pageable);
        try (Connection connection = DriverManager.getConnection(url, user, password)) {
            int totalUsers = count(connection);
            List<User> users = totalUsers == 0 ? new ArrayList<>()
                    : findAllOnPage(connection, pageable, "ORDER BY id");
            return new Page<>(users, totalUsers);
        } catch (SQLException e) {
            throw new RepositoryException("Pagination failed: " + e.getMessage());
        }
    }

    @Override
    public Page<User> findAllOnPage(Pageable pageable, Sort sort) {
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
            int totalUsers = count(connection);
            List<User> users = totalUsers == 0 ? new ArrayList<>()
                    : findAllOnPage(connection, pageable, orderBy);
            return new Page<>(users, totalUsers);
        } catch (SQLException e) {
            throw new RepositoryException("Sorted pagination failed: " + e.getMessage());
        }
    }

    private void validatePageable(Pageable pageable) {
        if (pageable == null || pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0)
            throw new IllegalArgumentException("page number must be >= 0 and page size must be > 0");
    }

    private static final Map<String, String> SORT_COLUMNS = Map.of(
            "id", "id",
            "first_name", "first_name",
            "last_name", "last_name",
            "username", "username");
}

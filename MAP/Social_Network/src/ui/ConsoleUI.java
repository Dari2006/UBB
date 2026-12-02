package ui;

import Domain.Friendship;
import Domain.User;
import service.FriendshipService;
import service.NetworkService;
import service.UserService;
import util.Page;
import util.Pageable;
import validator.RepositoryException;
import validator.ServiceException;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class ConsoleUI {

    private UserService userService;
    private FriendshipService friendshipService;
    private Scanner scanner;
    private NetworkService networkService;

    public ConsoleUI(UserService userService,
                     FriendshipService friendshipService,
                     NetworkService networkService) {

        this.userService = userService;
        this.friendshipService = friendshipService;
        this.networkService = networkService;
        this.scanner = new Scanner(System.in);
    }



    public void run() {
        while (true) {
            printMenu();

            String option = scanner.nextLine();

            try {
                switch (option) {
                    case "1":
                        addUser();
                        break;
                    case "2":
                        showUsers();
                        break;
                    case "3":
                        deleteUser();
                        break;
                    case "4":
                        addFriendship();
                        break;
                    case "5":
                        deleteFriendship();
                        break;
                    case "6":
                        showNumberOfCommunities();;
                        break;
                    case "7":
                        showMostSocialCommunity();
                        break;
                    case "8":
                        getUserByIdUI();
                        break;
                    case "9":
                        showFriendships();
                        break;
                    case "10":
                        getUserByUsername();
                    case "11":
                        updateUser();
                        break;
                    case "12":
                        showFriendsOnPage();
                        break;
                    case "0":
                        return;
                    default:
                        System.out.println("Invalid option");
                }
            }
            catch(NoSuchElementException e){
                System.out.println("user not found");
                e.printStackTrace();
            }
            catch(IllegalArgumentException e){
                System.out.println(e.getMessage());
                e.printStackTrace();
            }
            catch(UnsupportedOperationException e){
                System.out.println("unimplemented method");
            }
            catch(RepositoryException e){
                System.out.println(e.getMessage());
                e.printStackTrace();
            }
            catch (ServiceException e){
                System.out.println(e.getMessage());
                e.printStackTrace();
            }
            catch (RuntimeException e) {
                System.out.println("Error: " + e.getMessage());
                e.printStackTrace();
            }
        }
    }

    private void printMenu() {
        System.out.println("""
                1. Add user
                2. Show users
                3. Delete user
                4. Add friendship
                5. Delete friendship
                6. Show number of communities
                7. Show largest community
                8. Get user by ID
                9. Show all friendships
                10. Get user by username
                11. Update user
                12. Show a page of a user's friends
                0. Exit
                """);
    }

    private void addUser() {

        System.out.print("First name: ");
        String firstName = scanner.nextLine();

        System.out.print("Last name: ");
        String lastName = scanner.nextLine();

        System.out.print("Username: ");
        String username = scanner.nextLine();
        try{
            userService.addUser(firstName, lastName, username);
            System.out.println("User added!");
        }
        catch(RepositoryException | ServiceException e){
            System.out.println(e.getMessage());
        }
    }


    private void getUserByIdUI(){
        System.out.println("enter user ID: ");
        Long id = Long.parseLong(scanner.nextLine());

       userService.getUserById(id).ifPresentOrElse(System.out::println, () -> {
           System.out.println("user not found");
       });

    }

    private void getUserByUsername(){
        System.out.println("Enter username: ");
        String username = scanner.nextLine();

        if(userService.FindByUsername(username).stream().count() == 0L){
            System.out.println("user not found");
        }
        userService.FindByUsername(username).forEach(System.out::println);

    }

    private void showUsers() {
        int pageSize = readPageSize();
        showPaged("users", pageNumber -> userService.getUsersOnPage(
                new Pageable(pageNumber, pageSize)),
                user -> System.out.println(user + " " + user.getId()), "No users found.", pageSize);
    }



    private void updateUser() {
        System.out.print("ID user: ");
        Long id = Long.parseLong(scanner.nextLine());

        System.out.print("First name: ");
        String firstName = scanner.nextLine();

        System.out.print("Last name : ");
        String lastName = scanner.nextLine();

        System.out.print("Username : ");
        String username = scanner.nextLine();

        User user = new User(id, firstName, lastName, username);


        userService.updateUser(user);
        System.out.println("User updated!");

    }



    private void showFriendships(){
        int pageSize = readPageSize();
        showPaged("friendships", pageNumber -> friendshipService.getFriendshipsOnPage(
                new Pageable(pageNumber, pageSize)), System.out::println, "No friendships exist.", pageSize);
    }

    private int readPageSize() {
        System.out.print("Page size: ");
        return Integer.parseInt(scanner.nextLine());
    }



    private <T> void showPaged(String label, java.util.function.IntFunction<Page<T>> pageLoader,
                               java.util.function.Consumer<T> printer, String emptyMessage, int pageSize) {
        int pageNumber = 0;
        while (true) {
            Page<T> page = pageLoader.apply(pageNumber);
            int totalElements = page.getTotalNumberOfElements();
            int totalPages = (totalElements + pageSize - 1) / pageSize;
            if (totalElements == 0) {
                System.out.println(emptyMessage);
                return;
            }

            System.out.println("\n" + label.substring(0, 1).toUpperCase() + label.substring(1) + ":");
            page.getElementsOnPage().forEach(printer);
            System.out.println("Page " + (pageNumber + 1) + " of " + totalPages);
            System.out.println("[n] Next  [p] Previous  [q] Back to menu");
            String command = scanner.nextLine().trim().toLowerCase();
            if (command.equals("q")) return;
            if (command.equals("n")) {
                if (pageNumber + 1 < totalPages) pageNumber++;
                else System.out.println("Already on the last page.");
            } else if (command.equals("p")) {
                if (pageNumber > 0) pageNumber--;
                else System.out.println("Already on the first page.");
            } else {
                System.out.println("Enter n, p, or q.");
            }
        }
    }

    private void showFriendsOnPage() {
        System.out.print("User ID: ");
        Long userId = Long.parseLong(scanner.nextLine());
        int pageSize = readPageSize();

        int pageNumber = 0;
        while (true) {
            Page<User> page = friendshipService.getFriendsOnPage(
                    userId, new Pageable(pageNumber, pageSize));
            int totalFriends = page.getTotalNumberOfElements();
            int totalPages = (totalFriends + pageSize - 1) / pageSize;

            System.out.println("\nFriends:");
            boolean hasFriendsOnPage = page.getElementsOnPage().iterator().hasNext();
            if (hasFriendsOnPage) {
                for (User friend : page.getElementsOnPage())
                    System.out.println(friend + " " + friend.getId());
                System.out.println("Page " + (pageNumber + 1) + " of " + totalPages);
            } else {
                System.out.println("This user has no friends.");
                return;
            }
            System.out.println("[n] Next  [p] Previous  [q] Back to menu");
            String command = scanner.nextLine().trim().toLowerCase();

            if (command.equals("q"))
                return;
            if (command.equals("n")) {
                if (pageNumber + 1 < totalPages)
                    pageNumber++;
                else
                    System.out.println("Already on the last page.");
            } else if (command.equals("p")) {
                if (pageNumber > 0)
                    pageNumber--;
                else
                    System.out.println("Already on the first page.");
            } else {
                System.out.println("Enter n, p, or q.");
            }
        }
    }


    private void deleteUser() {

        System.out.print("User id: ");
        Long id = Long.parseLong(scanner.nextLine());

        friendshipService.deleteFriendshipsForUser(id);
        userService.deleteUser(id);

        System.out.println("User deleted!");
    }

    private void addFriendship() {


        try{
            System.out.print("First user id: ");
            Long user1Id = Long.parseLong(scanner.nextLine());
            System.out.print("Second user id: ");
            Long user2Id = Long.parseLong(scanner.nextLine());

            friendshipService.addFriendship(user1Id, user2Id);
        }
        catch(NumberFormatException e){
            System.out.println("not a number");
        }

        System.out.println("Friendship added!");
    }

    private void deleteFriendship() {

        System.out.print("Friendship id: ");
        Long id = Long.parseLong(scanner.nextLine());

        friendshipService.deleteFriendship(id);

        System.out.println("Friendship deleted!");
    }

    private void showNumberOfCommunities() {
        int number = networkService.getNumberOfCommunities();

        System.out.println("Number of communinties: " + number);
    }

    private void showMostSocialCommunity() {
        List<User> community = networkService.getMostSocialCommunity();

        System.out.println("Most social community:");

        if (community == null || community.isEmpty()) {
            System.out.println("No communities exist");
            return;
        }

        for (User user : community) {
            System.out.println(user);
        }
    }
}

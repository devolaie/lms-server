package ovh.devolaie.lms.repository;

import com.google.firebase.auth.FirebaseAuth;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ovh.devolaie.lms.database.entity.User;
import ovh.devolaie.lms.database.repository.UserRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles({"repoTest"})
@TestPropertySource(
        locations = "classpath:application-test.properties"
)
public class UserRepositoryTest {
    @MockitoBean
    private FirebaseAuth firebaseAuth;

    @Autowired
    private UserRepository userRepository;

    @Test
    void save_PersistsUser() {
        User user = User.builder()
                .uid("test-uid-123")
                .firstName("John")
                .lastName("Smith")
                .build();

        User savedUser = userRepository.save(user);

        assertThat(savedUser).isNotNull();
        assertThat(savedUser.getUid()).isEqualTo("test-uid-123");
        assertThat(savedUser.getFirstName()).isEqualTo("John");
        assertThat(savedUser.getLastName()).isEqualTo("Smith");
    }

    @Test
    void findByUid_WhenUserExists_ReturnsUser() {
        User user = User.builder()
                .uid("find-uid")
                .firstName("John")
                .lastName("Smith")
                .build();
        userRepository.save(user);

        Optional<User> found = userRepository.findByUid("find-uid");

        assertThat(found).isPresent();
        assertThat(found.get().getUid()).isEqualTo("find-uid");
        assertThat(found.get().getFirstName()).isEqualTo("John");
        assertThat(found.get().getLastName()).isEqualTo("Smith");
    }

    @Test
    void findByUid_WhenUserDoesNotExist_ReturnsEmpty() {
        Optional<User> found = userRepository.findByUid("nonexistent-uid");

        assertThat(found).isEmpty();
    }

    @Test
    void existsByUid_WhenUserExists_ReturnsTrue() {
        User user = User.builder()
                .uid("exists-uid")
                .firstName("John")
                .lastName("Smith")
                .build();
        userRepository.save(user);

        boolean exists = userRepository.existsByUid("exists-uid");

        assertThat(exists).isTrue();
    }

    @Test
    void existsByUid_WhenUserDoesNotExist_ReturnsFalse() {
        boolean exists = userRepository.existsByUid("nonexistent-uid");

        assertThat(exists).isFalse();
    }

    @Test
    void findById_WhenUserExists_ReturnsUser() {
        User user = User.builder()
                .uid("id-uid")
                .firstName("John")
                .lastName("Smith")
                .build();
        userRepository.save(user);

        Optional<User> found = userRepository.findById("id-uid");

        assertThat(found).isPresent();
        assertThat(found.get().getUid()).isEqualTo("id-uid");
    }

    @Test
    void deleteById_RemovesUser() {
        User user = User.builder()
                .uid("delete-uid")
                .firstName("John")
                .lastName("Smith")
                .build();
        userRepository.save(user);

        userRepository.deleteById("delete-uid");

        Optional<User> deleted = userRepository.findByUid("delete-uid");
        assertThat(deleted).isEmpty();
    }

    @Test
    void findAll_ReturnsAllUsers() {
        User user1 = User.builder()
                .uid("uid-1")
                .firstName("User")
                .lastName("One")
                .build();
        User user2 = User.builder()
                .uid("uid-2")
                .firstName("User")
                .lastName("Two")
                .build();
        User user3 = User.builder()
                .uid("uid-3")
                .firstName("User")
                .lastName("Three")
                .build();

        userRepository.saveAll(List.of(user1, user2, user3));

        List<User> allUsers = userRepository.findAll();

        assertThat(allUsers).hasSize(3);
        assertThat(allUsers).extracting(User::getUid)
                .containsExactlyInAnyOrder("uid-1", "uid-2", "uid-3");
    }

    @Test
    void save_UpdatesExistingUser() {
        User user = User.builder()
                .uid("update-uid")
                .firstName("Original")
                .lastName("Name")
                .build();
        userRepository.save(user);

        user.setFirstName("Updated");
        user.setLastName("Name2");
        userRepository.save(user);

        Optional<User> updated = userRepository.findByUid("update-uid");
        assertThat(updated).isPresent();
        assertThat(updated.get().getFirstName()).isEqualTo("Updated");
        assertThat(updated.get().getLastName()).isEqualTo("Name2");

        List<User> allUsers = userRepository.findAll();
        assertThat(allUsers).hasSize(1);
    }

    @Test
    void count_ReturnsCorrectNumber() {
        User user1 = User.builder()
                .uid("uid-1")
                .firstName("User")
                .lastName("One")
                .build();
        User user2 = User.builder()
                .uid("uid-2")
                .firstName("User")
                .lastName("Two")
                .build();

        userRepository.saveAll(List.of(user1, user2));

        long count = userRepository.count();
        assertThat(count).isEqualTo(2);
    }

    @Test
    void deleteAll_RemovesAllUsers() {
        User user1 = User.builder()
                .uid("uid-1")
                .firstName("User")
                .lastName("One")
                .build();
        User user2 = User.builder()
                .uid("uid-2")
                .firstName("User")
                .lastName("Two")
                .build();

        userRepository.saveAll(List.of(user1, user2));

        userRepository.deleteAll();
        ;

        assertThat(userRepository.count()).isZero();
    }

    @Test
    void save_WithNullUid_ThrowsException() {
        User user = User.builder()
                .uid(null)
                .firstName("Test")
                .lastName("Test")
                .build();

        Assertions.assertThrows(
                Exception.class,
                () -> {
                    userRepository.saveAndFlush(user);
                }
        );
    }

    @Test
    void save_WithNullFirstName_ThrowsException() {
        User user = User.builder()
                .uid("uid")
                .firstName(null)
                .lastName("Test")
                .build();

        Assertions.assertThrows(
                DataIntegrityViolationException.class,
                () -> {
                    userRepository.saveAndFlush(user);
                }
        );
    }

    @Test
    void save_WithNullLastName_ThrowsException() {
        User user = User.builder()
                .uid("uid")
                .firstName("Test")
                .lastName(null)
                .build();

        Assertions.assertThrows(
                DataIntegrityViolationException.class,
                () -> {
                    userRepository.saveAndFlush(user);
                }
        );
    }
}

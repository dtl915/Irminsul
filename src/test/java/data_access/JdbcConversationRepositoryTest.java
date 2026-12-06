package data_access;

import java.nio.file.Path;
import org.junit.jupiter.api.io.TempDir;

class JdbcConversationRepositoryTest extends ConversationRepositoryContractTest {
    /** A folder for this test's database. */
    @TempDir
    private Path tempDir;

    @Override
    protected Repositories createRepositories() {
        SqliteDatabase database = new SqliteDatabase(tempDir.resolve("test.db"));
        return new Repositories(new JdbcTopicRepository(database), new JdbcConversationRepository(database));
    }
}

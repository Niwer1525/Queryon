package niwer.queryon.queries.interaction;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import niwer.queryon.DataBase;
import niwer.queryon.QueryonEngine;
import niwer.queryon.QueryonEngineTest;
import niwer.queryon.TestUserTable;
import niwer.queryon.TestUserTable.TestUser;
import niwer.queryon.queries.Expressions;
import niwer.queryon.queries.interaction.SelectionManager.EnumOrder;

class SelectionManagerTest {

    @Test void testSelectionManagerSQL(@TempDir File tempDir) {
        final DataBase DB = QueryonEngineTest.setupUsersDB(tempDir);
        final String ESCAPED_TABLE_NAME = QueryonEngine.escapeString("user_table");

        final String SELECT_ALL = SelectionManager.select(DB, TestUserTable.class)
            .buildQuery();
        assertEquals("SELECT * FROM " + ESCAPED_TABLE_NAME, SELECT_ALL);

        final String SELECT_DISTINCT = SelectionManager.selectDistinct(DB, TestUserTable.class)
            .buildQuery();
        assertEquals("SELECT DISTINCT * FROM " + ESCAPED_TABLE_NAME, SELECT_DISTINCT);

        final String SELECT_COLUMNS = SelectionManager.select(DB, TestUserTable.class, "id", "name")
            .buildQuery();
        assertEquals("SELECT id, name FROM " + ESCAPED_TABLE_NAME, SELECT_COLUMNS);

        final String SELECT_COLUMNS_WHERE = SelectionManager.select(DB, TestUserTable.class, "id", "name")
            .where(Expressions.isGreaterThan("age", 25))
            .limit(25)
            .buildQuery();
        assertEquals("SELECT id, name FROM " + ESCAPED_TABLE_NAME + " WHERE age > ? LIMIT 25", SELECT_COLUMNS_WHERE);

        final String SELECT_COLUMNS_ORDER_BY = SelectionManager.select(DB, TestUserTable.class, "id", "name")
            .orderBy("id", EnumOrder.ASC)
            .orderBy("email", EnumOrder.ASC)
            .orderBy("name", EnumOrder.DESC)
            .buildQuery();
        assertEquals("SELECT id, name FROM " + ESCAPED_TABLE_NAME + " ORDER BY id ASC, email ASC, name DESC", SELECT_COLUMNS_ORDER_BY);

        final String SELECT_COLUMNS_ORDER_BY_WHERE = SelectionManager.select(DB, TestUserTable.class, "id", "name")
            .where(Expressions.isGreaterThan("age", 25))
            .orderBy("id", EnumOrder.ASC)
            .orderBy("email", EnumOrder.ASC)
            .orderBy("name", EnumOrder.DESC)
            .buildQuery();
        assertEquals("SELECT id, name FROM " + ESCAPED_TABLE_NAME + " WHERE age > ? ORDER BY id ASC, email ASC, name DESC", SELECT_COLUMNS_ORDER_BY_WHERE);
    }

    @Test void testSelectionInvalidValues(@TempDir File tempDir) {
        final DataBase DB = QueryonEngineTest.setupUsersDB(tempDir);

       assertThrows(IllegalArgumentException.class, () -> SelectionManager.select(null, TestUserTable.class));
       assertThrows(IllegalArgumentException.class, () -> SelectionManager.select(DB, null));

       assertThrows(IllegalArgumentException.class, () -> SelectionManager.selectDistinct(null, TestUserTable.class));
       assertThrows(IllegalArgumentException.class, () -> SelectionManager.selectDistinct(DB, null));

       assertDoesNotThrow(() -> SelectionManager.select(DB, TestUserTable.class, (String[]) null));
       assertDoesNotThrow(() -> SelectionManager.select(DB, TestUserTable.class, new String[] {}));

       assertDoesNotThrow(() -> SelectionManager.selectDistinct(DB, TestUserTable.class, (String[]) null));
       assertDoesNotThrow(() -> SelectionManager.selectDistinct(DB, TestUserTable.class, new String[] {}));
    }

    @Test void testSelectionManager(@TempDir File tempDir) {
        final DataBase DB = QueryonEngineTest.setupUsersDB(tempDir);

        InsertionManager.insert(DB, TestUserTable.class, "id", "name", "age")
            .rows(InsertionManager.of(1, "Alice", 30), InsertionManager.of(2, "Bob", 25), InsertionManager.of(3, "Carol", 28))
            .execute();
        
        final TestUser SINGLE_USER = SelectionManager.select(DB, TestUserTable.class).where(Expressions.isEqualTo("name", "Alice")).executeSerializable(TestUser.class);
        assertEquals("Alice", SINGLE_USER.name());
        
        final List<TestUser> USERS = SelectionManager.select(DB, TestUserTable.class).executeList(TestUser.class);
        assertEquals(3, USERS.size());
        assertEquals("Alice", USERS.get(0).name());
        assertEquals("Bob", USERS.get(1).name());
        assertEquals("Carol", USERS.get(2).name());

        final List<TestUser> PROJECTED_USERS = SelectionManager.select(DB, TestUserTable.class, "id").executeList(TestUser.class);
        assertEquals(3, PROJECTED_USERS.size());
        assertEquals(1, PROJECTED_USERS.get(0).id());
        assertNull(PROJECTED_USERS.get(0).name());
        assertEquals(0, PROJECTED_USERS.get(0).age());

        assertTrue(SelectionManager.select(DB, TestUserTable.class, "id").where(Expressions.isEqualTo("id", 1)).executeHasResult());

        assertEquals(3, SelectionManager.select(DB, TestUserTable.class, "id").executeCountResults());

        final int ID = SelectionManager.select(DB, TestUserTable.class, "id")
            .where(Expressions.isEqualTo("id", 1))
            .executePrimitive(int.class);
        assertEquals(1, ID);
    }

    @Test void testSelectionManagerToMap(@TempDir File tempDir) {
        final DataBase DB = QueryonEngineTest.setupUsersDB(tempDir);

        InsertionManager.insert(DB, TestUserTable.class, "id", "name", "age")
            .rows(InsertionManager.of(1, "Alice", 30), InsertionManager.of(2, "Bob", 25), InsertionManager.of(3, "Carol", 28))
            .execute();
        
        final List<Map<String, Object>> USERS = SelectionManager.select(DB, TestUserTable.class).executeMap();
        assertEquals(3, USERS.size()); // 3 rows
        assertEquals("Alice", USERS.get(0).get("name"));
        assertEquals("Bob", USERS.get(1).get("name"));
        assertEquals("Carol", USERS.get(2).get("name"));
    }
}
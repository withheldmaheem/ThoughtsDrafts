package com.marufallammahim.thoughtsdrafts.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectRepositoryTest {
    @Test fun createTrimsAndPersistsName() = runBlocking {
        val dao = FakeProjectDao()
        val project = ProjectRepository(dao).create("  Research  ")
        assertEquals("Research", project.name)
        assertEquals(project, dao.projects.single())
    }
    @Test fun createRejectsBlankNames() = runBlocking {
        val repository = ProjectRepository(FakeProjectDao())
        assertTrue(runCatching { repository.create("   ") }.isFailure)
    }

    @Test fun renameRejectsBlankAndPersistsTrimmedName() = runBlocking {
        val dao = FakeProjectDao().apply { upsertProject(ProjectEntity("p1", "Old")) }
        val repository = ProjectRepository(dao)
        repository.rename("p1", "  New name ")
        assertEquals("New name", dao.getProject("p1")?.name)
        assertTrue(runCatching { repository.rename("p1", " ") }.isFailure)
    }
    @Test fun archiveRemovesProjectFromActiveFlow() = runBlocking {
        val dao = FakeProjectDao().apply { upsertProject(ProjectEntity("p1", "Project")) }
        ProjectRepository(dao).archive("p1")
        assertTrue(dao.observeProjects().first().isEmpty())
        assertTrue(dao.getProject("p1")!!.archived)
    }
    @Test fun deleteRunsDetachAndDeleteInsideInjectedTransaction() = runBlocking {
        val dao = FakeProjectDao().apply { upsertProject(ProjectEntity("p1", "Project")); attached["n1"] = "p1" }
        var transactionEntered = false
        ProjectRepository(dao, runInTransaction = { block ->
            transactionEntered = true
            block()
        }).delete("p1")
        assertTrue(transactionEntered)
        assertNull(dao.attached["n1"])
        assertNull(dao.getProject("p1"))
        assertTrue(dao.detachedBeforeDelete)
    }

    @Test fun archivedProjectCanBeObservedAndUnarchived() = runBlocking {
        val dao = FakeProjectDao().apply { upsertProject(ProjectEntity("p1", "Project")); archiveProject("p1", 2L) }
        val repository = ProjectRepository(dao)
        assertEquals(listOf("p1"), repository.observeArchivedProjects().first().map { it.id })
        repository.unarchive("p1")
        assertTrue(repository.observeArchivedProjects().first().isEmpty())
        assertEquals(listOf("p1"), repository.observeProjects().first().map { it.id })
    }
    @Test fun activeNoteCountReflectsOnlyNonArchivedAttachedNotes() = runBlocking {
        val dao = FakeProjectDao().apply { attached["n1"] = "p1"; attached["n2"] = "p1"; archivedNotes += "n2" }
        assertEquals(1, ProjectRepository(dao).observeActiveNoteCount("p1").first())
    }

    private class FakeProjectDao : ProjectDao {
        val projects = mutableListOf<ProjectEntity>()
        val attached = mutableMapOf<String, String?>()
        val archivedNotes = mutableSetOf<String>()
        var detachedBeforeDelete = false
        override fun observeProjects(): Flow<List<ProjectEntity>> = flowOf(projects.filterNot { it.archived })
        override fun observeArchivedProjects(): Flow<List<ProjectEntity>> = flowOf(projects.filter { it.archived })
        override fun observeActiveNoteCount(id: String): Flow<Int> = flowOf(attached.count { (noteId, projectId) -> projectId == id && noteId !in archivedNotes })
        override suspend fun getProject(id: String) = projects.firstOrNull { it.id == id }
        override suspend fun upsertProject(project: ProjectEntity) { projects.removeAll { it.id == project.id }; projects += project }
        override suspend fun upsertProjects(projects: List<ProjectEntity>) { projects.forEach { upsertProject(it) } }
        override suspend fun exportProjects(): List<ProjectEntity> = projects.toList()
        override suspend fun renameProject(id: String, name: String, updatedAt: Long) {
            val i = projects.indexOfFirst { it.id == id }; if (i >= 0) projects[i] = projects[i].copy(name = name, updatedAt = updatedAt)
        }
        override suspend fun archiveProject(id: String, updatedAt: Long) {
            val i = projects.indexOfFirst { it.id == id }; if (i >= 0) projects[i] = projects[i].copy(archived = true, updatedAt = updatedAt)
        }
        override suspend fun detachNotes(id: String, updatedAt: Long) { attached.entries.filter { it.value == id }.forEach { it.setValue(null) }; detachedBeforeDelete = true }
        override suspend fun unarchiveProject(id: String, updatedAt: Long) { val i = projects.indexOfFirst { it.id == id }; if (i >= 0) projects[i] = projects[i].copy(archived = false, updatedAt = updatedAt) }
        override suspend fun deleteProject(id: String) { check(detachedBeforeDelete); projects.removeAll { it.id == id } }
        override suspend fun activeNoteCount(id: String) = attached.count { (noteId, projectId) -> projectId == id && noteId !in archivedNotes }
    }
}

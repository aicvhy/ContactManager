package com.example.contactmanager.repository;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.example.contactmanager.database.ContactDao;
import com.example.contactmanager.database.ContactDatabase;
import com.example.contactmanager.model.Contact;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ContactRepository {

    private final ContactDao contactDao;
    private final ExecutorService executorService;

    public ContactRepository(Application application) {
        ContactDatabase db = ContactDatabase.getInstance(application);
        contactDao = db.contactDao();
        executorService = Executors.newFixedThreadPool(4);
    }

    public void insert(Contact contact, InsertCallback callback) {
        executorService.execute(() -> {
            long id = contactDao.insert(contact);
            if (callback != null) callback.onInserted((int) id);
        });
    }

    public void update(Contact contact) {
        executorService.execute(() -> contactDao.update(contact));
    }

    public void update(Contact contact, Runnable onComplete) {
        executorService.execute(() -> {
            contactDao.update(contact);
            if (onComplete != null) onComplete.run();
        });
    }

    public void delete(Contact contact) {
        executorService.execute(() -> contactDao.delete(contact));
    }

    public void deleteById(int id) {
        executorService.execute(() -> contactDao.deleteById(id));
    }

    public void deleteAll() {
        executorService.execute(contactDao::deleteAll);
    }

    public LiveData<List<Contact>> getAllContactsLive() {
        return contactDao.getAllContactsLive();
    }

    public LiveData<List<Contact>> getFavoriteContactsLive() {
        return contactDao.getFavoriteContactsLive();
    }

    public LiveData<List<Contact>> getContactsByGroupLive(String group) {
        return contactDao.getContactsByGroupLive(group);
    }

    public LiveData<List<String>> getAllGroupsLive() {
        return contactDao.getAllGroupsLive();
    }

    public LiveData<List<Contact>> searchContacts(String query) {
        return contactDao.searchContacts("%" + query + "%");
    }

    public LiveData<List<Contact>> getContactsSortedByRecent() {
        return contactDao.getContactsSortedByRecent();
    }

    public LiveData<List<Contact>> getContactsSortedByCompany() {
        return contactDao.getContactsSortedByCompany();
    }

    public void updateFavoriteStatus(int id, boolean isFavorite) {
        executorService.execute(() -> contactDao.updateFavoriteStatus(id, isFavorite));
    }

    public void getContactById(int id, ContactCallback callback) {
        executorService.execute(() -> {
            Contact contact = contactDao.getContactById(id);
            if (callback != null) callback.onResult(contact);
        });
    }

    public void getAllContacts(ListCallback callback) {
        executorService.execute(() -> {
            List<Contact> contacts = contactDao.getAllContacts();
            if (callback != null) callback.onResult(contacts);
        });
    }

    public interface InsertCallback {
        void onInserted(int id);
    }

    public interface ContactCallback {
        void onResult(Contact contact);
    }

    public interface ListCallback {
        void onResult(List<Contact> contacts);
    }
}

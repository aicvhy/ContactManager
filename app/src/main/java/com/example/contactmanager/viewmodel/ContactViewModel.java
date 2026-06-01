package com.example.contactmanager.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.contactmanager.model.Contact;
import com.example.contactmanager.repository.ContactRepository;

import java.util.List;

public class ContactViewModel extends AndroidViewModel {

    private final ContactRepository repository;
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");
    private final MutableLiveData<SortMode> sortMode = new MutableLiveData<>(SortMode.NAME);
    private final MutableLiveData<String> selectedGroup = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> showFavoritesOnly = new MutableLiveData<>(false);

    private final LiveData<List<Contact>> contacts;
    private final LiveData<List<String>> allGroups;

    public enum SortMode {
        NAME, RECENT, COMPANY
    }

    public ContactViewModel(@NonNull Application application) {
        super(application);
        repository = new ContactRepository(application);
        allGroups = repository.getAllGroupsLive();

        // Build contacts LiveData based on search/sort/filter state
        contacts = Transformations.switchMap(searchQuery, query -> {
            if (query != null && !query.trim().isEmpty()) {
                return repository.searchContacts(query.trim());
            }
            return Transformations.switchMap(showFavoritesOnly, favOnly -> {
                if (Boolean.TRUE.equals(favOnly)) {
                    return repository.getFavoriteContactsLive();
                }
                return Transformations.switchMap(selectedGroup, group -> {
                    if (group != null && !group.isEmpty()) {
                        return repository.getContactsByGroupLive(group);
                    }
                    return Transformations.switchMap(sortMode, mode -> {
                        if (mode == SortMode.RECENT) {
                            return repository.getContactsSortedByRecent();
                        } else if (mode == SortMode.COMPANY) {
                            return repository.getContactsSortedByCompany();
                        } else {
                            return repository.getAllContactsLive();
                        }
                    });
                });
            });
        });
    }

    public LiveData<List<Contact>> getContacts() {
        return contacts;
    }

    public LiveData<List<String>> getAllGroups() {
        return allGroups;
    }

    public void setSearchQuery(String query) {
        searchQuery.setValue(query);
    }

    public void setSortMode(SortMode mode) {
        sortMode.setValue(mode);
    }

    public void setSelectedGroup(String group) {
        selectedGroup.setValue(group);
        showFavoritesOnly.setValue(false);
    }

    public void setShowFavoritesOnly(boolean show) {
        showFavoritesOnly.setValue(show);
        selectedGroup.setValue(null);
    }

    public void clearFilters() {
        searchQuery.setValue("");
        selectedGroup.setValue(null);
        showFavoritesOnly.setValue(false);
        sortMode.setValue(SortMode.NAME);
    }

    public void insert(Contact contact, ContactRepository.InsertCallback callback) {
        repository.insert(contact, callback);
    }

    public void update(Contact contact) {
        contact.setUpdatedAt(System.currentTimeMillis());
        repository.update(contact);
    }

    public void update(Contact contact, Runnable onComplete) {
        contact.setUpdatedAt(System.currentTimeMillis());
        repository.update(contact, onComplete);
    }

    public void delete(Contact contact) {
        repository.delete(contact);
    }

    public void deleteById(int id) {
        repository.deleteById(id);
    }

    public void deleteAll() {
        repository.deleteAll();
    }

    public void toggleFavorite(Contact contact) {
        boolean newState = !contact.isFavorite();
        contact.setFavorite(newState);
        repository.updateFavoriteStatus(contact.getId(), newState);
    }

    public void getContactById(int id, ContactRepository.ContactCallback callback) {
        repository.getContactById(id, callback);
    }

    public void getAllContacts(ContactRepository.ListCallback callback) {
        repository.getAllContacts(callback);
    }

    public boolean isShowingFavorites() {
        return Boolean.TRUE.equals(showFavoritesOnly.getValue());
    }

    public String getSelectedGroup() {
        return selectedGroup.getValue();
    }

    public String getSearchQuery() {
        return searchQuery.getValue();
    }
}

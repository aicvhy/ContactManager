package com.example.contactmanager.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.example.contactmanager.model.Contact;

import java.util.List;

@Dao
public interface ContactDao {

    @Insert
    long insert(Contact contact);

    @Update
    void update(Contact contact);

    @Delete
    void delete(Contact contact);

    @Query("DELETE FROM contacts WHERE id = :id")
    void deleteById(int id);

    @Query("DELETE FROM contacts")
    void deleteAll();

    @Query("SELECT * FROM contacts ORDER BY first_name ASC, last_name ASC")
    LiveData<List<Contact>> getAllContactsLive();

    @Query("SELECT * FROM contacts ORDER BY first_name ASC, last_name ASC")
    List<Contact> getAllContacts();

    @Query("SELECT * FROM contacts WHERE id = :id")
    Contact getContactById(int id);

    @Query("SELECT * FROM contacts WHERE is_favorite = 1 ORDER BY first_name ASC, last_name ASC")
    LiveData<List<Contact>> getFavoriteContactsLive();

    @Query("SELECT * FROM contacts WHERE group_name = :group ORDER BY first_name ASC, last_name ASC")
    LiveData<List<Contact>> getContactsByGroupLive(String group);

    @Query("SELECT DISTINCT group_name FROM contacts WHERE group_name IS NOT NULL AND group_name != '' ORDER BY group_name ASC")
    LiveData<List<String>> getAllGroupsLive();

    @Query("SELECT * FROM contacts WHERE " +
            "first_name LIKE :query OR " +
            "last_name LIKE :query OR " +
            "phone_primary LIKE :query OR " +
            "phone_secondary LIKE :query OR " +
            "phone_work LIKE :query OR " +
            "email_personal LIKE :query OR " +
            "email_work LIKE :query OR " +
            "company LIKE :query " +
            "ORDER BY first_name ASC, last_name ASC")
    LiveData<List<Contact>> searchContacts(String query);

    @Query("SELECT * FROM contacts WHERE " +
            "first_name LIKE :query OR " +
            "last_name LIKE :query OR " +
            "phone_primary LIKE :query OR " +
            "phone_secondary LIKE :query OR " +
            "phone_work LIKE :query OR " +
            "email_personal LIKE :query OR " +
            "email_work LIKE :query OR " +
            "company LIKE :query " +
            "ORDER BY first_name ASC, last_name ASC")
    List<Contact> searchContactsSync(String query);

    @Query("SELECT COUNT(*) FROM contacts")
    int getContactCount();

    @Query("SELECT * FROM contacts ORDER BY updated_at DESC")
    LiveData<List<Contact>> getContactsSortedByRecent();

    @Query("SELECT * FROM contacts ORDER BY company ASC, first_name ASC, last_name ASC")
    LiveData<List<Contact>> getContactsSortedByCompany();

    @Query("UPDATE contacts SET is_favorite = :isFavorite WHERE id = :id")
    void updateFavoriteStatus(int id, boolean isFavorite);

    @Query("SELECT * FROM contacts WHERE phone_primary = :phone OR phone_secondary = :phone OR phone_work = :phone LIMIT 1")
    Contact findContactByPhone(String phone);
}

package com.example.tasklyy.Local.DB

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Users")
data class UserEntity(

    @PrimaryKey(autoGenerate = true)
    val userId: Int = 0,


    @ColumnInfo(name = "user_name")
    var userName: String = "",

    @ColumnInfo(name = "password")
    var passWord: String = "",

    @ColumnInfo(name = "first_name")
    var firstName: String = "",

    @ColumnInfo(name = "last_name")
    var lastName: String = "",
    @ColumnInfo(name = "email_id")
    var emailId: String = "",

    @ColumnInfo(name = "profile_pic")
    var profilePic: String? = null,
) {
    // This part is optional but highly recommended for performance in lists.
    // It ensures two UserEntity objects are considered "equal" if their IDs match,
    // avoiding slow comparisons of the ByteArray.
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as UserEntity
        return userId == other.userId
    }

    override fun hashCode(): Int {
        return userId
    }
}
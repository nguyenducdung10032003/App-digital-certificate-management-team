package com.example.certification_management.DataHelper;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.certification_management.Dao.CertificateDao;
import com.example.certification_management.Dao.CertificateTagDao;
import com.example.certification_management.Dao.ExportHistoryDao;
import com.example.certification_management.Dao.PublicShowcaseDao;
import com.example.certification_management.Dao.ReminderDao;
import com.example.certification_management.Dao.ShareHistoryDao;
import com.example.certification_management.Dao.ShowcaseCertificateDao;
import com.example.certification_management.Dao.TagDao;
import com.example.certification_management.Dao.UserDao;
import com.example.certification_management.Entity.Certificate;
import com.example.certification_management.Entity.CertificateTag;
import com.example.certification_management.Entity.ExportHistory;
import com.example.certification_management.Entity.PublicShowcase;
import com.example.certification_management.Entity.Reminder;
import com.example.certification_management.Entity.ShareHistory;
import com.example.certification_management.Entity.ShowcaseCertificate;
import com.example.certification_management.Entity.Tag;
import com.example.certification_management.Entity.User;
import com.example.certification_management.Utils.Converters;
import com.example.certification_management.Utils.PasswordHasher;

import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {
        User.class,
        Certificate.class,
        Tag.class,
        CertificateTag.class,
        PublicShowcase.class,
        ShowcaseCertificate.class,
        Reminder.class,
        ShareHistory.class,
        ExportHistory.class
}, version = 1, exportSchema = false)
@TypeConverters({Converters.class})
public abstract class AppDatabase extends RoomDatabase {
    public abstract CertificateDao certificateDao();
    public abstract UserDao userDao();
    public abstract TagDao tagDao();
    public abstract CertificateTagDao certificateTagDao();
    public abstract PublicShowcaseDao publicShowcaseDao();
    public abstract ShowcaseCertificateDao showcaseCertificateDao();
    public abstract ReminderDao reminderDao();
    public abstract ShareHistoryDao shareHistoryDao();
    public abstract ExportHistoryDao exportHistoryDao();

    private static volatile AppDatabase INSTANCE;
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "certification_db")
                            .addCallback(sRoomDatabaseCallback)
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    // Callback to pre-populate the database with sample data
    private static final RoomDatabase.Callback sRoomDatabaseCallback = new RoomDatabase.Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            super.onCreate(db);

            databaseWriteExecutor.execute(() -> {
                // Get DAOs
                UserDao userDao = INSTANCE.userDao();
                CertificateDao certificateDao = INSTANCE.certificateDao();
                TagDao tagDao = INSTANCE.tagDao();
                CertificateTagDao certificateTagDao = INSTANCE.certificateTagDao();
                PublicShowcaseDao publicShowcaseDao = INSTANCE.publicShowcaseDao();
                ShowcaseCertificateDao showcaseCertificateDao = INSTANCE.showcaseCertificateDao();
                ReminderDao reminderDao = INSTANCE.reminderDao();
                ShareHistoryDao shareHistoryDao = INSTANCE.shareHistoryDao();
                ExportHistoryDao exportHistoryDao = INSTANCE.exportHistoryDao();

                // Clear all data (for development/testing)
                userDao.deleteAllUsers();
                certificateDao.deleteAllCertificates();
                tagDao.deleteAllTags();
                certificateTagDao.deleteAllCertificateTags();
                publicShowcaseDao.deleteAllPublicShowcases();
                showcaseCertificateDao.deleteAllShowcaseCertificates();
                reminderDao.deleteAllReminders();
                shareHistoryDao.deleteAllShareHistories();
                exportHistoryDao.deleteAllExportHistories();

                // 👤 Sample Users
                String hashedPassword = PasswordHasher.hashPassword("password123");

                User user1 = new User("minhlq@gmail.com", "Lê Quang Minh", hashedPassword);
                long userId1 = userDao.insert(user1);

                User user2 = new User("dungnd@gmail.com", "Nguyễn Đức Dũng", hashedPassword);
                long userId2 = userDao.insert(user2);

                User user3 = new User("locp@gmail.com", "Phạm Lộc", hashedPassword);
                long userId3 = userDao.insert(user3);

                User user4 = new User("huyenvtt@gmail.com", "Vũ Thị Thu Huyền", hashedPassword);
                long userId4 = userDao.insert(user4);

                User user5 = new User("phucnt@gmail.com", "Nguyễn Thành Phúc", hashedPassword);
                long userId5 = userDao.insert(user5);

                // 🏷️ Sample Tags
                long tagId1 = tagDao.insert(new Tag("Cloud Computing"));
                long tagId2 = tagDao.insert(new Tag("Mobile Development"));
                long tagId3 = tagDao.insert(new Tag("Web Development"));
                long tagId4 = tagDao.insert(new Tag("Data Science"));
                long tagId5 = tagDao.insert(new Tag("Cybersecurity"));
                long tagId6 = tagDao.insert(new Tag("Project Management"));
                long tagId7 = tagDao.insert(new Tag("Programming"));
                long tagId8 = tagDao.insert(new Tag("AI & Machine Learning"));

                // 📜 Sample Certificates for User 1
                Date now = new Date();
                Date oneYearFromNow = new Date(now.getTime() + 365L * 24 * 60 * 60 * 1000);
                Date sixMonthsFromNow = new Date(now.getTime() + 180L * 24 * 60 * 60 * 1000);
                Date threeMonthsFromNow = new Date(now.getTime() + 90L * 24 * 60 * 60 * 1000);
                Date expiredDate = new Date(now.getTime() - 30L * 24 * 60 * 60 * 1000);

                // Certificate 1: AWS - Active
                Certificate cert1 = new Certificate(
                        (int) userId1,
                        "AWS Certified Solutions Architect",
                        "Amazon Web Services",
                        "AWS-SAA-C03-12345",
                        new Date(now.getTime() - 60L * 24 * 60 * 60 * 1000),
                        oneYearFromNow,
                        "https://img-c.udemycdn.com/open-badges/v2/badge-class/1445194948/image7879818108719238597.png"
                );
                long certId1 = certificateDao.insert(cert1);

                // Certificate 2: Google - Active
                Certificate cert2 = new Certificate(
                        (int) userId1,
                        "Associate Android Developer",
                        "Google",
                        "AAD-67890-XYZ",
                        new Date(now.getTime() - 45L * 24 * 60 * 60 * 1000),
                        sixMonthsFromNow,
                        "https://miro.medium.com/v2/resize:fit:1400/1*hzy-QHo8x4OK5-n8FNzdMA.png"
                );
                long certId2 = certificateDao.insert(cert2);

                // Certificate 3: Microsoft - Expiring soon
                Certificate cert3 = new Certificate(
                        (int) userId1,
                        "Azure Fundamentals AZ-900",
                        "Microsoft",
                        "MS-AZ900-ABC123",
                        new Date(now.getTime() - 300L * 24 * 60 * 60 * 1000),
                        threeMonthsFromNow,
                        "https://img-c.udemycdn.com/open-badges/v2/badge-class/1461449489/image193214236496861289.png"
                );
                long certId3 = certificateDao.insert(cert3);

                // Certificate 4: Scrum - Expired
                Certificate cert4 = new Certificate(
                        (int) userId1,
                        "Professional Scrum Master I",
                        "Scrum.org",
                        "PSM-I-456789",
                        new Date(now.getTime() - 400L * 24 * 60 * 60 * 1000),
                        expiredDate,
                        "https://example.com/certificates/psm1.pdf"
                );
                cert4.setArchived(true);
                long certId4 = certificateDao.insert(cert4);
                certificateDao.update(cert4);

                // Certificate 5: Archived certificate
                Certificate cert5 = new Certificate(
                        (int) userId1,
                        "Oracle Java SE 8 Programmer",
                        "Oracle",
                        "OCP-JAVA-789012",
                        new Date(now.getTime() - 500L * 24 * 60 * 60 * 1000),
                        new Date(now.getTime() - 100L * 24 * 60 * 60 * 1000),
                        "https://example.com/certificates/java_ocp.pdf"
                );
                cert5.setArchived(true);
                long certId5 = certificateDao.insert(cert5);
                certificateDao.insert(cert5);

                // Certificate for User 2
                Certificate cert6 = new Certificate(
                        (int) userId2,
                        "Google Cloud Professional Architect",
                        "Google Cloud",
                        "GCP-PCA-345678",
                        new Date(now.getTime() - 30L * 24 * 60 * 60 * 1000),
                        oneYearFromNow,
                        "https://example.com/certificates/gcp_architect.pdf"
                );
                long certId6 = certificateDao.insert(cert6);

                // 🔗 Certificate-Tag Relationships
                certificateTagDao.insert(new CertificateTag((int) certId1, (int) tagId1));
                certificateTagDao.insert(new CertificateTag((int) certId1, (int) tagId6));
                certificateTagDao.insert(new CertificateTag((int) certId2, (int) tagId2));
                certificateTagDao.insert(new CertificateTag((int) certId2, (int) tagId7));
                certificateTagDao.insert(new CertificateTag((int) certId3, (int) tagId1));
                certificateTagDao.insert(new CertificateTag((int) certId4, (int) tagId6));
                certificateTagDao.insert(new CertificateTag((int) certId5, (int) tagId7));
                certificateTagDao.insert(new CertificateTag((int) certId6, (int) tagId1));

                // 🎯 Public Showcases
                PublicShowcase showcase1 = new PublicShowcase(
                        (int) userId1,
                        "My Cloud & Mobile Portfolio",
                        "minh-cloud-portfolio"
                );
                long showcaseId1 = publicShowcaseDao.insert(showcase1);

                PublicShowcase showcase2 = new PublicShowcase(
                        (int) userId2,
                        "Google Cloud Expertise",
                        "dung-gcp-expert"
                );
                long showcaseId2 = publicShowcaseDao.insert(showcase2);

                // 🔗 Showcase-Certificate Relationships
                showcaseCertificateDao.insert(new ShowcaseCertificate((int) showcaseId1, (int) certId1));
                showcaseCertificateDao.insert(new ShowcaseCertificate((int) showcaseId1, (int) certId2));
                showcaseCertificateDao.insert(new ShowcaseCertificate((int) showcaseId1, (int) certId3));
                showcaseCertificateDao.insert(new ShowcaseCertificate((int) showcaseId2, (int) certId6));

                // ⏰ Reminders
                Reminder reminder1 = new Reminder(
                        (int) certId3,
                        "1_month_before",
                        new Date(threeMonthsFromNow.getTime() - 30L * 24 * 60 * 60 * 1000)
                );
                reminderDao.insert(reminder1);

                Reminder reminder2 = new Reminder(
                        (int) certId3,
                        "1_week_before",
                        new Date(threeMonthsFromNow.getTime() - 7L * 24 * 60 * 60 * 1000)
                );
                reminderDao.insert(reminder2);

                // 📤 Share Histories
                ShareHistory share1 = new ShareHistory(
                        (int) certId1,
                        "hr@techcompany.com",
                        "https://example.com/share/aws-cert-123",
                        new Date(now.getTime() + 30L * 24 * 60 * 60 * 1000)
                );
                share1.setAccessCount(3);
                shareHistoryDao.insert(share1);

                ShareHistory share2 = new ShareHistory(
                        (int) certId2,
                        "recruiter@startup.com",
                        "https://example.com/share/android-cert-456",
                        new Date(now.getTime() + 14L * 24 * 60 * 60 * 1000)
                );
                shareHistoryDao.insert(share2);

                // 📊 Export Histories
                ExportHistory export1 = new ExportHistory(
                        (int) userId1,
                        "pdf",
                        "https://example.com/exports/minh_certificates_2024.pdf"
                );
                exportHistoryDao.insert(export1);

                ExportHistory export2 = new ExportHistory(
                        (int) userId1,
                        "csv",
                        "https://example.com/exports/minh_certificates_2024.csv"
                );
                exportHistoryDao.insert(export2);
            });
        }
    };
}
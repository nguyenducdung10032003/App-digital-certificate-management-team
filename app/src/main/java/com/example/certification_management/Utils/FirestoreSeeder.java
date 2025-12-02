//package com.example.certification_management.Utils;
//
//import android.content.Context;
//import android.util.Log;
//import android.widget.Toast;
//
//import com.example.certification_management.Entity.Certificate;
//import com.example.certification_management.Entity.ExportHistory;
//import com.example.certification_management.Entity.PublicShowcase;
//import com.example.certification_management.Entity.Reminder;
//import com.example.certification_management.Entity.ShareHistory;
//import com.example.certification_management.Entity.Tag;
//import com.example.certification_management.Entity.User;
//
//import com.google.firebase.auth.FirebaseAuth;
//import com.google.firebase.auth.FirebaseUser;
//import com.google.firebase.firestore.DocumentReference;
//import com.google.firebase.firestore.FirebaseFirestore;
//import com.google.firebase.firestore.WriteBatch;
//
//import java.util.Arrays;
//import java.util.Calendar;
//import java.util.Date;
//import java.util.List;
//
//public class FirestoreSeeder {
//
//    private static final String TAG = "FirestoreSeeder";
//    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
//    private final FirebaseAuth mAuth = FirebaseAuth.getInstance();
//    private final Context context;
//
//    public FirestoreSeeder(Context context) {
//        this.context = context;
//    }
//
//    public void seedAllData() {
//        Log.d(TAG, "Starting to seed all data...");
//        Toast.makeText(context, "Bắt đầu tạo dữ liệu mẫu...", Toast.LENGTH_SHORT).show();
//
//        // Cập nhật tên người dùng cho phù hợp với log lỗi của bạn
//        createUserAndSeed("minh.le@demo.com", "password123", "Lê Quang Minh");
//        createUserAndSeed("duc.dung@demo.com", "password123", "Nguyễn Đức Dũng");
//    }
//
//    private void createUserAndSeed(String email, String password, String fullName) {
//        mAuth.createUserWithEmailAndPassword(email, password)
//                .addOnCompleteListener(task -> {
//                    if (task.isSuccessful()) {
//                        FirebaseUser firebaseUser = task.getResult().getUser();
//                        if (firebaseUser != null) {
//                            Log.d(TAG, "Sample user '" + fullName + "' created with UID: " + firebaseUser.getUid());
//                            seedDataForUser(firebaseUser, fullName);
//                        }
//                    } else {
//                        // Nếu tài khoản đã tồn tại, tiến hành đăng nhập để lấy thông tin
//                        mAuth.signInWithEmailAndPassword(email, password).addOnCompleteListener(signInTask -> {
//                            if (signInTask.isSuccessful()) {
//                                FirebaseUser firebaseUser = signInTask.getResult().getUser();
//                                if (firebaseUser != null) {
//                                    Log.d(TAG, "Sample user '" + fullName + "' already exists. Logged in with UID: " + firebaseUser.getUid());
//                                    seedDataForUser(firebaseUser, fullName);
//                                }
//                            } else {
//                                Log.w(TAG, "Failed to create or sign in sample user '" + fullName + "'.", signInTask.getException());
//                            }
//                        });
//                    }
//                });
//    }
//
//    private void seedDataForUser(FirebaseUser firebaseUser, String fullName) {
//        String userId = firebaseUser.getUid();
//        String email = firebaseUser.getEmail();
//
//        WriteBatch batch = db.batch();
//
//        // ## 1. Gieo dữ liệu cho User Document
//        User user = new User(email, fullName);
//        DocumentReference userRef = db.collection("users").document(userId);
//        batch.set(userRef, user);
//
//        // ## 2. Gieo dữ liệu cho Certificates (sub-collection)
//        Calendar cal = Calendar.getInstance();
//
//        // Cert 1: AWS - còn hạn
//        cal.add(Calendar.YEAR, 1);
//        Date expirationDate1 = cal.getTime();
//        Certificate cert1 = new Certificate("AWS Certified Cloud Practitioner", "Amazon Web Services", "AWS-12345ABC", new Date(), expirationDate1, "https://example.com/aws.pdf", Arrays.asList("Cloud", "AWS"));
//        DocumentReference cert1Ref = userRef.collection("certificates").document();
//        batch.set(cert1Ref, cert1);
//
//        // Cert 2: Google - còn hạn
//        cal.add(Calendar.YEAR, 2);
//        Date expirationDate2 = cal.getTime();
//        Certificate cert2 = new Certificate("Associate Android Developer", "Google", "GGL-67890XYZ", new Date(), expirationDate2, "https://example.com/google.pdf", Arrays.asList("Android", "Google", "Mobile"));
//        DocumentReference cert2Ref = userRef.collection("certificates").document();
//        batch.set(cert2Ref, cert2);
//
//        // Cert 3: Scrum - Sắp hết hạn (15 ngày)
//        cal = Calendar.getInstance();
//        cal.add(Calendar.DAY_OF_MONTH, 15);
//        Date expirationDate3 = cal.getTime();
//        Certificate cert3 = new Certificate("Scrum Master Certified", "Scrum Alliance", "SM-A1B2C3D4", new Date(), expirationDate3, "https://example.com/scrum.pdf", Arrays.asList("Agile", "Management"));
//        DocumentReference cert3Ref = userRef.collection("certificates").document();
//        batch.set(cert3Ref, cert3);
//
//        // Cert 4: IELTS - Đã hết hạn
//        cal = Calendar.getInstance();
//        cal.add(Calendar.YEAR, -1);
//        Date issueDate4 = cal.getTime();
//        cal.add(Calendar.YEAR, 2); // Giả sử chứng chỉ có hạn 2 năm
//        Date expirationDate4 = cal.getTime();
//        Certificate cert4 = new Certificate("IELTS Academic 8.0", "British Council", "IELTS-E5F6G7H8", issueDate4, expirationDate4, "https://example.com/ielts.pdf", Arrays.asList("Language", "English"));
//        DocumentReference cert4Ref = userRef.collection("certificates").document();
//        batch.set(cert4Ref, cert4);
//
//        // Cert 5: Azure - Đã lưu trữ (Archived)
//        cal = Calendar.getInstance();
//        cal.add(Calendar.YEAR, 1);
//        Date expirationDate5 = cal.getTime();
//        Certificate cert5 = new Certificate("Azure Fundamentals AZ-900", "Microsoft", "MS-I9J0K1L2", new Date(), expirationDate5, "https://example.com/azure.pdf", Arrays.asList("Cloud", "Microsoft"));
//        cert5.setArchived(true); // Đánh dấu đã lưu trữ
//        DocumentReference cert5Ref = userRef.collection("certificates").document();
//        batch.set(cert5Ref, cert5);
//
//        // ## 3. Gieo dữ liệu cho Tags (sub-collection)
//        List<String> tagNames = Arrays.asList("Cloud", "Mobile", "Management", "Language", "Microsoft", "Google", "AWS", "English", "Agile");
//        for(String tagName : tagNames) {
//            Tag tag = new Tag(tagName);
//            batch.set(userRef.collection("tags").document(), tag);
//        }
//
//        // ## 4. Gieo dữ liệu cho PublicShowcase (sub-collection)
//        List<String> showcaseCertIds = Arrays.asList(cert1Ref.getId(), cert2Ref.getId());
//        PublicShowcase showcase = new PublicShowcase("My Cloud & Mobile Certs", "cloud-mobile-showcase", showcaseCertIds);
//        batch.set(userRef.collection("public_showcases").document(), showcase);
//
//        // ## 5. Gieo dữ liệu cho ShareHistory (sub-collection của cert1)
//        ShareHistory share1 = new ShareHistory("hr@company.com", "https://example.com/share/unique1", expirationDate1);
//        ShareHistory share2 = new ShareHistory("manager@company.com", "https://example.com/share/unique2", expirationDate1);
//        batch.set(cert1Ref.collection("share_histories").document(), share1);
//        batch.set(cert1Ref.collection("share_histories").document(), share2);
//
//        // ## 6. Gieo dữ liệu cho Reminder (sub-collection của cert3)
//        cal = Calendar.getInstance();
//        cal.add(Calendar.DAY_OF_MONTH, 8); // Nhắc trước 1 tuần (15 - 7 = 8)
//        Reminder reminder = new Reminder("1_week_before", cal.getTime());
//        batch.set(cert3Ref.collection("reminders").document(), reminder);
//
//        // ## 7. Gieo dữ liệu cho ExportHistory (sub-collection)
//        ExportHistory export = new ExportHistory("pdf", "https://example.com/export/report.pdf");
//        batch.set(userRef.collection("export_history").document(), export);
//
//        // Thực thi tất cả các thao tác ghi
//        batch.commit()
//                .addOnSuccessListener(aVoid -> {
//                    String successMsg = "Successfully seeded all data for user " + fullName;
//                    Log.d(TAG, successMsg);
//                    Toast.makeText(context, successMsg, Toast.LENGTH_SHORT).show();
//                })
//                .addOnFailureListener(e -> {
//                    String errorMsg = "Error seeding data for user " + fullName;
//                    Log.w(TAG, errorMsg, e);
//                    Toast.makeText(context, errorMsg + ": " + e.getMessage(), Toast.LENGTH_LONG).show();
//                });
//    }
//}
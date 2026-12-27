# গিটহাব থেকে APK রিলিজ করার নির্দেশিকা (GitHub APK Release Guide)

এই প্রজেক্টে **GitHub Actions** অটোমেশন যুক্ত করা আছে (`.github/workflows/release-apk.yml`), যা স্বয়ংক্রিয়ভাবে টেস্ট চালিয়ে **APK বিল্ড করে GitHub Releases পেজে প্রকাশ করে**।

---

## ১. প্রজেক্টটি গিটহাবে পুশ করুন (Push to GitHub)

AI Studio চ্যাটের **GitHub বাটন** ব্যবহার করে আপনার প্রজেক্টটি একটি GitHub রিপোজিটরিতে পুশ/সিঙ্ক করুন।

---

## ২. APK রিলিজ তৈরি করুন (Create a Release)

দুটি সহজ উপায়ে APK রিলিজ তৈরি করতে পারবেন:

### পদ্ধতি A: ভার্সন ট্যাগ দিয়ে (স্বয়ংক্রিয়)
টার্মিনালে নিচের কমান্ডটি চালালে স্বয়ংক্রিয়ভাবে বিল্ড হয়ে **Releases** পেজে APK যুক্ত হয়ে যাবে:

```bash
git tag v1.0.0
git push origin v1.0.0
```

### পদ্ধতি B: GitHub ওয়েবসাইট থেকে (ম্যানুয়াল)
1. আপনার GitHub রিপোজিটরিতে গিয়ে **Actions** ট্যাবে ক্লিক করুন।
2. বাম পাশ থেকে **Release Android APK** সিলেক্ট করুন।
3. **Run workflow** বাটনে ক্লিক করে ভার্সন ট্যাগ (যেমন `v1.0.0`) দিন এবং রান করুন।
4. বিল্ড শেষ হলে **Releases** পেজ (এবং Actions Artifact) থেকে `.apk` ফাইলটি ডাউনলোড করুন।

> **নোট:** কোনো সিক্রেট সেট করা না থাকলে ওয়ার্কফ্লোটি নিরাপদভাবে **ইনস্টলযোগ্য Preview APK (debug-signed)** রিলিজ করবে — যাতে সাথে সাথেই ফোনে ইনস্টল করে পরীক্ষা করতে পারেন।

---

## ৩. প্রোডাকশন Signed Release APK (ঐচ্ছিক কিন্তু সুপারিশকৃত)

স্থায়ী রিলিজ কি-স্টোর দিয়ে APK সাইন করতে চাইলে (যাতে ভবিষ্যতে আগের অ্যাপ আনইনস্টল না করেই আপডেট দেওয়া যায়):

### ধাপ ক: কি-স্টোর তৈরি করুন (নিজের কম্পিউটারে)
```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA -keysize 2048 -validity 10000
```

### ধাপ খ: Base64 টেক্সট কপি করুন
```bash
# Linux / macOS
base64 -w 0 my-upload-key.jks   # macOS: base64 -i my-upload-key.jks | tr -d '\n'
```

### ধাপ গ: GitHub Secrets-এ যুক্ত করুন
GitHub রিপোজিটরিতে যান: **Settings → Secrets and variables → Actions → New repository secret**

| Secret Name | মান (Value) |
| :--- | :--- |
| `KEYSTORE_BASE64` | উপরের Base64 করা পুরো টেক্সট |
| `STORE_PASSWORD` | কি-স্টোরের পাসওয়ার্ড |
| `KEY_PASSWORD` | `upload` alias-এর পাসওয়ার্ড |

> ⚠️ **নিরাপত্তা:** কখনোই `my-upload-key.jks` ফাইল বা পাসওয়ার্ড সরাসরি কোডে বা গিটহাবে কমিট করবেন না। সবসময় GitHub Secrets ব্যবহার করুন।

এই ৩টি সিক্রেট যুক্ত করার পর যেকোনো নতুন `v*` ট্যাগ বা **Run workflow** দিলেই পূর্ণাঙ্গ **Signed Release APK** ও SHA-256 চেকসাম প্রকাশিত হবে।

# تحديث دفتري — نسخة GitHub

آخر التعديلات: البحث بالاسم والهاتف في الدين والتسديد، تصحيح فترات الاستحقاق، وإنشاء دفتر افتراضي عند عدم وجود دفاتر، ونقل إدارة الدفاتر إلى زر الدفاتر.

- مسار البناء الحالي: Actions → Daftari Windows installer 3.1.3. يجمع الكود من المصدر، ينفذ الاختبارات، ويجهز ملف EXE عبر Inno Setup.
- يبقى مسار 3.1.1 القديم للتشغيل اليدوي فقط، ولا يُستخدم للتوزيع الحالي.
- رقم الإصدار بقي 3.1.3. لا تُحدَّث ملفات GitHub Releases القديمة تلقائياً؛ يمكن تنزيل المثبّت الجديد من Artifacts بعد نجاح البناء.
- لا توجد بيانات مستخدم حقيقية في هذا المشروع. لم تتغير بنية قاعدة البيانات.
- راجع README-NETBEANS-AR.md لتشغيل المشروع محلياً. اختبار المثبّت على Windows مطلوب قبل النشر.

---

# دفتري | DAFTARI 3.0
برنامج إدارة ديون الزبائن — Java 17 / Swing / JDBC / HSQLDB، محلي دون إنترنت.

## التشغيل على Windows
1. فك الضغط بالكامل؛ لا تشغل JAR من داخل ZIP.
2. شغّل run.bat. يجب أن يتوفر Java 17 أو أحدث في PATH. لا يحتاج البرنامج اتصالاً بالإنترنت.
3. اختر إنشاء رمز حماية أو المتابعة بدون رمز. أنشئ الدفتر الأول باسم من اختيارك.
4. زر الدفاتر أعلى النافذة يتيح إنشاء وفتح وإعادة تسمية وحذف الدفاتر. القائمة المنسدلة تبدّل الدفتر الحالي مباشرة.
5. زر بحث عن زبون في لوحة التحكم ينقلك إلى البحث الحي بالاسم أو الهاتف.
6. من الإعدادات يمكنك تفعيل الرمز، تغييره أو إلغاؤه. الرمز عام لجميع الدفاتر (4–8 أرقام).

للتجربة ببيانات افتراضية ودفترين منفصلين استخدم demo.bat. بيانات التجربة منفصلة عن البيانات الحقيقية.

## فتح الكود في NetBeans
الكود في src/main/java/daftar. صممنا هذه النسخة برمجياً باستخدام Swing، لا بملفات .form الخاصة بمصمم NetBeans.
- أنشئ Java with Ant > Java Project with Existing Sources، واختر src/main/java كمجلد Source Packages.
- أضف dist/lib/hsqldb.jar إلى Libraries، واختر daftar.App بوصفه Main Class، وUTF-8 لترميز المصدر.
- أو استخدم build.xml الموجود عبر Ant (هدف run أو jar). يمكن بناء المشروع من سطر الأوامر باستخدام scripts/build.bat دون Maven أو تنزيل مكتبات.
- scripts/test.bat يشغّل اختبارات منطق الأعمال والنسخة الجديدة؛ scripts/build.sh مكافئ Linux. اختبارات SwingSmoke تحتاج سطح مكتب أو Xvfb، ولا تُشغّل مع الاختبارات العادية تلقائياً.

## الملفات
- App.java: الواجهة الرئيسية، البحث، إدارة الدفاتر، الديون، التسديدات والتقارير.
- AccessScreen.java: الترحيب، إنشاء الرمز، الدخول.
- PinStore.java: حالة الحماية العامة واشتقاق الرمز باستخدام PBKDF2-HMAC-SHA256 وملح عشوائي.
- Notebooks.java: إنشاء وفتح وفصل وحذف الدفاتر.
- Ledger.java: قواعد العمل والتحقق من المبالغ والأرصدة والنسخ.
- Model.java: نموذج البيانات.
- HsqlStore.java و Store.java: التخزين وقاعدة البيانات والنسخ الاحتياطية.
- docs/screenshots-v3: لقطات حقيقية من تشغيل واجهات البرنامج ببيانات تجريبية.
- docs/test-results-v3.txt و docs/gui-test-results.txt: النتائج الفعلية.

## البيانات والحذف
النسخة الجديدة تستخدم مجلد %LOCALAPPDATA%\Daftari-v3 (التجربة Daftari-v3-demo). كل دفتر له قاعدة HSQLDB خاصة داخل notebooks بمعرف UUID؛ لا يتشارك الزبائن أو الديون بين الدفاتر. اختيار الحماية محفوظ في protection.data خارج الدفاتر.
- حذف دفتر: تأكيد بكتابة اسمه، ثم نقله إلى deleted-notebooks بدل محوه النهائي. إذا حُذف آخر دفتر يغلق التطبيق، ويطلب إنشاء دفتر عند التشغيل التالي. للاسترداد اليدوي أغلق التطبيق وانسخ مجلد الدفتر المحذوف إلى notebooks باسم UUID الأصلي (أول 36 حرفاً) إذا لم يوجد مجلد بذلك الاسم. احتفظ بنسخة إضافية قبل هذه العملية.
- حذف زبون بلا حركات: حذف فعلي. زبون ذو سجل مالي ورصيد صفر: أرشفة؛ يمكن استعادته من شاشة الزبائن. لا يُحذف زبون عليه دين قائم.
- النسخ الاحتياطية تخص الدفتر الحالي، ولا تغيّر رمز البرنامج عند الاستعادة. لتأمين كل الدفاتر أنشئ نسخة لكل دفتر واحفظها خارج الحاسبة. الاستيراد ينشئ دفتراً جديداً من نسخة V2/V3 صالحة؛ لا ينقل PIN القديم. النسخة V3 لا تمسح V2 ولا تستورد بياناتها تلقائياً.

## ملاحظات وحدود
PIN يحمي الدخول عبر الواجهة وليس تشفيراً لملفات البيانات؛ لا تعتمد عليه ضد من يملك وصولاً مباشراً لملفات Windows. يفضل رمز طويل غير متوقع. لا توجد استعادة تلقائية لرمز منسي. احمِ حساب Windows ومجلد البيانات والنسخ الاحتياطية. محرك HSQLDB المرفق قديم ومخصص هنا للتجربة المحلية الأكاديمية؛ يلزم تحديثه ومراجعة الأمان قبل الاستخدام التجاري.
اختُبر Java 17 target على Linux/JDK 21 مع HSQLDB، واختبارات واجهة فعلية باستخدام Xvfb. لم يُختبر Windows/NetBeans أو الطابعة أو jpackage على Windows. سكربت إنشاء نسخة EXE محمولة مرفق وليس مثبتاً جاهزاً. لا تنقل مجلدات البيانات بين الإصدارات مباشرة.

### V3.1 — Repeat launch
Opening the app again with the same data directory requests activation of the existing window (including login dialogs), instead of launching a second database writer. The original data directory is unchanged. Java Swing requests focus; the operating system may restrict foreground activation. Cross-process activation and lock-release tests passed under Linux/Xvfb; Windows runtime verification remains pending.

## GitHub Actions Windows installer
Push this project root (including `.github/workflows/windows.yml`) to branch `main`.
Open Actions > Build Daftari for Windows > latest successful run > Artifacts > Daftari-Windows-x64.
Extract the artifact and run the EXE. The installer includes a Java runtime. To publish a release, push tag `v3.1.0` after checking the first build. The installer is unsigned. The workflow has not yet run on GitHub. User data stays outside the installation, in LOCALAPPDATA/Daftari-v3.

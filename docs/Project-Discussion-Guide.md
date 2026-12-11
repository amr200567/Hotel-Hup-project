# دليل مناقشة HotelHub

## شو بيعمل البرنامج؟

HotelHub نظام حجوزات على الـConsole. موظف الاستقبال بسجّل ضيف، بختار غرفة وتواريخ وإضافات، وبدفّع وبسجّل الدخول والخروج. فريق الـHousekeeping بنظّف الغرف وبكمّل المهام. المدير بغيّر سياسة التسعير ومزود الدفع وبطلع تقرير شهري. البيانات بالذاكرة طول الجلسة.

## شو كانت مشاكل الـLegacy؟

`HotelManager.bookRoom` كانت تبحث عن غرفة، تسعّر، تخزّن، تبعث إيميل وتطبع الإيصال. باقي النظام معتمد عليها لدرجة إن أي تعديل بالسعر ممكن يأثر على خطوات ثانية. جدول Part A فيه 15 مشكلة، وهي:

1. خلط المسؤوليات في HotelManager.
2. switch ثابت بفرّع على نوع الغرفة.
3. MaintenanceRoom بتكسر توقع إن كل Room بترجّع سعر.
4. HousekeepingStaff مجبور ينفّذ الحجز وبيرمي استثناء.
5. تقرير وتسويق في HousekeepingStaff موجودين كـmethods فاضية.
6. إنشاء قاعدة البيانات والإيميل جوّا HotelManager.
7. تخزين الحجز كنص CSV، والفاصلة باسم الضيف بتخبّص الفهارس.
8. التوفّر حسب رقم الغرفة بدون تواريخ.
9. سعر الصيف حسب تاريخ تشغيل البرنامج بدل الوصول.
10. الحقل Room.clean مفتوح للتعديل.
11. جدول MySqlDatabase قابل للتعديل من الخارج.
12. الاسترداد مجرد رقم ظاهر بالإيميل.
13. التقرير بدون شهر أو إشغال.
14. double بالأسعار ممكن يعمل مشكلة تقريب.
15. بادئة VIP: بالاسم بتقرر الخصم.

## اقرأ UML مع الكود

علامة + public، و- private، و# protected، و~ package-private. خط متصل Association بعني مرجع بين الكلاسات، والـAggregation ماسة فاضية بتوضح عناصر بتقدر تعيش لحالها مثل observers. الـComposition ماسة معبية لمكوّن تابع للحجز مثل سجل الاسترداد. المثلث بخط متصل Generalization يعني extends، والمثلث بخط متقطّع Realization يعني implements. السهم المتقطّع Dependency بعني استخدام زي Builder لما يستدعي PricingPolicy. التعددية 1 معناها عنصر واحد، 0..1 اختياري و0..* أي عدد. كل Booking عنده Room واحدة، والغرفة ممكن ترتبط بحجوزات متعددة بفترات مختلفة.

## تتبّع العمليات

- `Main.main` بقرأ rooms.txt وhotel.properties. `Main.session` بجهّز الـrepositories والسياسات والمراقبين والـClock وبحقنهم من خلال constructors. `HotelSession` بمرّر الخدمات للـConsole.
- `RoomLoader.load` بقرأ الصف، بدوّر على RoomFactory حسب المفتاح، وبنادي create. `Room.charges` بتجمع سعر الليالي والرسم مرة واحدة. RoomStatus بيمثّل وضع الغرفة الحالي فقط.
- `Guest` و`Email` و`DateRange` و`Money` immutable. `DateRange.overlaps` بستخدم [start, end) فممكن الضيف الثاني يوصل بيوم خروج الأول. `Money` بتخزّن BigDecimal بمقياس منزلتين وHALF_UP عند النتيجة.
- `Console.create` بجهّز `Booking.Builder`. `BookingService.create` بتعطيه ID وسياسة سعر، وبعدين `build` بتتحقق وبتثبّت المبلغ. `requireAvailability` بتتأكد من الغرفة المسجّلة وحجوزاتها قبل حفظ الحجز.
- `PricingPolicy.quote` بتستدعي adjust وبعدين VAT. Standard بتطبّق الصيف، الإقامة الطويلة والعضوية بالترتيب. Ramadan بتستبدلهم بـ0.85. مثال P3: 1510 × 1.20 × 0.90 × 0.90 × 1.16 = 1702.56 بعد التقريب.
- `PendingState.pay` بتستعمل PaymentGateway. PayFastAdapter بحوّل لسنتات وGlobalPayAdapter بترجم الاستثناء. بعد النجاح Booking بتحتفظ بـReceipt وبصير CONFIRMED. إذا الدفع فشل بتضل PENDING وبنقدر نعيد المحاولة.
- `ConfirmedState.cancel` بتحسب الأيام من Clock، وبتستخدم RefundPolicy. 7+ أيام كامل، 2–6 نص، أقل من 2 صفر، وGOLD كامل. `Receipt.refund` بتستخدم بوابة الدفع الأصلية. سجل Refund بينكتب بس بعد نجاح الاسترداد.
- `ConfirmedState.checkIn` بتتحقق من التاريخ، و`Room.occupy` بتتأكد إن الغرفة AVAILABLE. `CheckedInState.checkOut` بتحوّلها DIRTY. `ConfirmedState.noShow` مسموحة من يوم الوصول وبعده وبتحرّر الفترة بدون استرداد.
- `EventPublisher.publish` ببعت BookingEvent للـEmailObserver وSmsObserver وAuditObserver وHousekeepingObserver. الـSMS بده رقم. `HousekeepingService.clean` بتتحقق من المهمة والغرفة، بتحوّلها AVAILABLE، وبتشيل المهمة من قائمة المهام المعلّقة.
- `CommandHistory` بيدير مكدسين. execute ناجح بيفضّي redo. undo أو redo فاشل بخلّي الحركة على مكدسها. `CheckOutCommand.undo` بتستعمل الـreversal من BookingService، وبترجّع CHECKED_IN وOCCUPIED إذا مهمة التنظيف بعدها موجودة. إلغاء بعد استرداد مدفوع عامل حاجز للتراجع.
- `ReportService.generate` بعدّ تقاطع الليالي مع الشهر، وبقسم على عدد الغرف × أيام الشهر. بيحسب المبالغ المؤهلة في شهر الوصول وبيخصم الاسترداد في شهر الدفع. `export` بكتب نص. هاد تفسير لازم تأكدوه مع المدرّس.
- `Repository.all` بترجع list snapshot من InMemoryRepository. القائمة نفسها ثابتة، وفيها كيانات مثل Room وحالتها بتتغير من خلال عملياتها.

## الأنماط الثمانية

| النمط | كيف تشرحه | لو شلناه | سؤال تعديل مباشر |
|---|---|---|---|
| Factory Method | RoomLoader بطلب create من RoomFactory المسجّلة، والـFactory بتنشئ النوع الصحيح | switch للأنواع داخل القارئ | أضف FamilyRoom وFactory وسجّلهم في Main وrooms.txt |
| Builder | Booking.Builder بجمع البيانات الاختيارية وبيثبّت الكائن عند build | constructor طويل أو setters بتسمح بحجز ناقص | حط حقل اختياري جديد واعرضه بعد البناء |
| Strategy | PricingPolicy بتبدّل Standard/Ramadan، وRefundPolicy بتفصل سياسة Gold | شروط الأسعار والاسترداد متداخلة بالخدمة | أضف سياسة سعر وسجّلها بخيارات المدير أو جرّب سياسة Refund للـSILVER |
| Decorator | ExtraDecorator بيلف PriceCalculator ويضيف رسمه، ثم السياسة بتطبّق الضرائب | شروط منفصلة لكل إضافة أو لكل تركيبة | أضف LaundryDecorator وسجّله مع Extra |
| Adapter | PayFastAdapter وGlobalPayAdapter بخلّوا الخدمتين تحت PaymentGateway | كل عملية حجز بتعرف شكل كل SDK | أضف mock adapter وجرّب رفض الدفع ثم الاسترداد |
| State | Booking بيوجّه الحركة للكائن الحالي وهاد الكائن بقرّر النقلة | سلسلة شروط حسب الحالة بكل حركة | اشرح وين تحط شرط وصول جديد وكيف تختبره |
| Observer | EventPublisher ببعت نفس الحدث لمراقبين مستقلين | booking service بتنادي كل قناة مباشرة | أضف observer بلخّص أحداث التدقيق وسجّله في Main |
| Command | CommandHistory بيستدعي execute وundo وبينقل العملية بين المكدسين | الواجهة بتعيد بناء الحالة بإيدها | اشرح آلية رفض undo بعد التنظيف وكيف تثبت سلامة المكدس |

## SOLID بأسئلة مناقشة

- SRP: ليش HousekeepingService مستقلة عن ReportService؟ لأن التنظيف وحساب الشهر بيتغيّروا لأسباب مختلفة.
- OCP: شو بيتعدّل لو أضفت نوع غرفة؟ كلاس الغرفة والـfactory وتسجيلها والصف، وRoomLoader بضل يقرأ نفس الصيغة.
- LSP: ليش MAINTENANCE صفة للغرفة؟ كل Room لازم تدعم charges حسب نفس العقد. القيود الفيزيائية منفصلة.
- ISP: ليش BookingObserver فيه onEvent بس؟ لأنه كل مراقب لازم يعرف عقد الحدث فقط، وموظف التنظيف ما بده عقد حجز وتسويق.
- DIP: كيف اختبرت رفض استرداد بدون SDK حقيقي؟ BookingService بتتعامل مع PaymentGateway، فبنحقن TrialGateway بتتصرف حسب الاختبار.

## أسئلة متوقعة

- ليش السعر ما بتغير بعد تبديل السياسة؟ Booking.total نهائي ومحسوب مرة في Builder، والسياسة الجديدة بتنمرّر للحجوزات الجديدة.
- لو GlobalPay رفض مبلغ Y2؟ الحجز ضل PENDING لأن الحالة ما بتتغير قبل نجاح الـSDK. PayFast بقبل 3784.50.
- ليش GOLD ما بوخذ refund بعد no-show؟ سياسة Gold بتنطبق داخل confirmed cancellation، وNoShowState ما بسمح cancel.
- ليش بقدر أحجز غرفة DIRTY بس ما بقدر أسكنها؟ الحجز بيحجز فترة بالتقويم. الدخول بيعتمد على وضع الغرفة الفعلي في يوم الوصول.
- شو بصير لو ألغيت حجز بدون رد مبلغ وانحجزت نفس الفترة؟ التراجع بفحص overlap مرة ثانية وبرفض بدون تعديل مكدس التاريخ.
- كيف تجرّب تعديل التقرير؟ غيّر ReportService.generate، حدد تفسير التاريخ، وشغّل اختبار إقامة فبراير–مارس واختبار الاسترداد بشهر مختلف.
- شو ممكن يصير لو خدمتين اشتغلوا بنفس الوقت؟ النسخة الحالية Console واحدة. بالنقل لاستخدام متعدد لازم نضيف ضمان ذرية على مستوى حجز الفترة والدفع الخارجي.

## عرض 18 دقيقة بدون شرائح

| الوقت | العرض |
|---|---|
| 0–2 | شغّل الـLegacy أو افتح Legacy-Run.txt، وبيّن مشكلتين من الكود |
| 2–5 | افتح UML النهائي واشرح Main والـrepositories وفصل وضع الغرفة عن الحجز |
| 5–9 | اعمل حجز لليوم، جرّب overlap، ادفع، اعمل check-in وcheck-out |
| 9–12 | اعمل Undo وRedo، اعرض المهمة، اعمل clean، وجرب undo بعد التنظيف |
| 12–15 | غيّر السياسة ومزود الدفع، اعرض التقرير وسجل التدقيق وشغّل Appendix A |
| 15–18 | كل طالب يشرح جزء من كود صاحبه، وجرّبوا تعديل صغير على سياسة أو observer |

قبل العرض تأكدوا من تاريخ الجهاز. للحالات المرتبطة بتاريخ قديم، شغّلوا AcceptanceScenarios بالـClock الثابت. وزّعوا الشرح بين حسن وعمرو، وراجعوا الإنجاز الفعلي لكل واحد واستخدام الذكاء الاصطناعي.

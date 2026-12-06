# Source of truth for the UI strings: key | English | Chinese. Run: python3 tools/strings.py . (writes values/ and values-zh/strings.xml)
# key | English | Chinese
T = r"""
acknowledge|Acknowledge|确认
acknowledged|Acknowledged|已确认
done|Done|完成
held|held until the critical phase ends|关键阶段结束后再推送
held_count|%1$s non-safety alerts held until the critical phase ends|%1$s 条非安全提醒暂缓，关键阶段结束后推送
act_away|Away from seat|离座
act_eating|Eating|用餐
act_laptop|On a laptop|用电脑
act_phone|On phone|看手机
act_reading|Reading|阅读
act_resting|Awake, resting|醒着休息
act_sleeping|Sleeping|睡觉
act_watching|Watching|看影视
alert_assistance|Call button|呼唤铃
alert_belts_open|Seat belts open|安全带未系
alert_bin_open|Bin open|行李架未关
alert_device_overheat|Device overheating|电子设备过热
alert_door_armed|Door still armed at the gate|停机后舱门仍在预位
alert_evacuation|Evacuation|撤离
alert_illness|Passenger unwell|乘客不适
alert_item_left|Item left behind|物品遗留
alert_lav_no_movement|No movement in lavatory|洗手间内无动静
alert_lav_occupied_belts_on|Lavatory occupied, belt sign on|系好安全带灯亮时洗手间有人
alert_medical|Medical call|医疗呼叫
alert_seat_not_upright|Seats not upright|座椅靠背未调直
alert_smoke_report|Smoke reported|乘客报告烟雾
alert_turbulence|Turbulence|颠簸
alerts_title|Alerts (%1$s)|告警（%1$s）
armed|Armed|预位
disarmed|Disarmed|解除预位
assist_blnd|Blind passenger|视障乘客
assist_deaf|Deaf passenger|听障乘客
assist_inf|Infant on lap|怀抱婴儿
assist_umnr|Unaccompanied minor|无成人陪伴儿童
assist_wchc|Wheelchair, carried to seat|轮椅（需抬至座位）
assist_wchs|Wheelchair, cannot climb steps|轮椅（不能上下台阶）
bag|Cabin bag|手提行李
belts_on|SEAT BELT SIGN ON|安全带灯亮
cabin_ready|Cabin ready at %1$s|%1$s 客舱准备完毕
cabin_wifi|Cabin Wi-Fi · CabinGuard|客舱 Wi-Fi · CabinGuard
cap_belongings_summary|Belongings: %1$s items left on board, %2$s back with their owners, %3$s sent to lost and found with a reference number.|遗留物品：共 %1$s 件，%2$s 件已回到失主手中，%3$s 件转交失物招领并附查询编号。
cap_belts_check|%1$s passengers still unbuckled. Their seats light up on the crew phones, so nobody walks every aisle.|还有 %1$s 位乘客没系安全带，座位直接亮在乘务员手机上，不用每条过道都走一遍。
cap_boarding|Next flight boarding. The same system runs the take-off secure round.|下一航班登机，同一套系统负责起飞前的客舱安全检查。
cap_cabin_secure_landing|Cabin secure for landing in %1$s, zone by zone, from sensor readings.|落地前客舱安全检查 %1$s 完成，按区域、依据传感器读数。
cap_cabin_secure_takeoff|Cabin secure for take-off in %1$s.|起飞前客舱安全检查 %1$s 完成。
cap_cleaning|Cabin empty. The cleaning plan is ready before the cleaners board: %1$s minutes for a team of 6.|客舱已清空。清洁人员登机前清洁计划已就绪：6 人团队需 %1$s 分钟。
cap_deplaning|Parked. %1$s passengers get a reminder about items in their seat pocket or bin.|已停靠。%1$s 位乘客收到提醒：座椅口袋或行李架里还有物品。
cap_descent|Descent. The landing secure round starts; each zone checklist fills itself from the seats.|开始下降。落地前安全检查启动，各区检查单由座椅数据自动填写。
cap_door_armed|Door %1$s is still armed at the gate. Opening it would fire the slide. Alert sent before anyone touches the handle.|停机后 %1$s 门仍在预位，此时开门会放出滑梯。在有人碰门把手之前就发出了告警。
cap_evac_done|All %1$s out in %2$s (the plan said %3$s).|%1$s 人全部撤出，用时 %2$s（计划 %3$s）。
cap_evac_plan|Evacuation plan ready in seconds: %1$s with door guidance, %2$s if everyone heads for the nearest door.|几秒内算出撤离方案：有出口引导 %1$s，人人奔向最近出口则需 %2$s。
cap_evacuate|EVACUATE. Each phone shows its own door, and doors re-balance as queues form.|撤离！每部手机显示各自的出口，排队变长时实时重新分配。
cap_illness|Passenger %1$s feels unwell. %2$s nearby seats are marked for disinfection after landing.|%1$s 乘客身体不适，附近 %2$s 个座位已标记，落地后优先消毒。
cap_item_left|Passenger %1$s left something behind. App, then SMS, then a call; the crew at door %2$s will hand it over.|%1$s 乘客遗留物品。先推送 App，再发短信，再打电话；%2$s 门乘务员负责交还。
cap_lav_ok|Lavatory %1$s: the passenger is fine. Alert closed.|洗手间 %1$s：乘客无恙，告警关闭。
cap_lav_still|No movement in lavatory %1$s for a while. Crew asked to check.|洗手间 %1$s 有人但长时间无动静，已通知乘务员查看。
cap_lav_unlocked|Someone is in lavatory %1$s without locking the door. The lock says vacant; the presence sensor knows better.|有人进了洗手间 %1$s 却没锁门。门锁显示无人，存在传感器知道有人。
cap_medical_call|Medical call from %1$s. Nearest registered medical volunteer: %2$s.|%1$s 发出医疗呼叫。最近的登记医护志愿者：%2$s。
cap_night_cruise|Night cruise. %1$s passengers share phone safety data; seats report belts, recline and activity.|夜间巡航。%1$s 位乘客共享手机安全数据，座椅上报安全带、靠背和活动状态。
cap_overheat_caution|Crew acknowledged the alert at %1$s and is on the way.|乘务员已确认 %1$s 的告警，正在赶去。
cap_overheat_secured|Phone secured and cooling. Alert closed; it goes into the incident report.|手机已处置并降温。告警关闭，自动写入事件报告。
cap_overheat_start|The phone at %1$s is heating up fast. The rate of rise, not one temperature, raises the alert.|%1$s 的手机温度快速上升。触发告警的是升温速度，而不是某个温度值。
cap_overheat_warning|Still rising: CAUTION escalates to WARNING.|温度仍在上升：注意升级为警告。
cap_rejected|Rejected take-off.|中断起飞。
cap_takeoff|Take-off roll. Critical phase: only safety alerts get through.|起飞滑跑。关键阶段：只推送安全告警。
cap_touchdown|Touchdown.|接地。
cap_turb_forecast|Moderate turbulence forecast in %1$s. The plan says who stops what, in which order.|预报 %1$s 后出现中度颠簸。计划列出谁停什么、按什么顺序。
cap_turb_onset|Turbulence. Phones in the cabin confirm it zone by zone.|颠簸开始。客舱里的手机逐区确认。
cap_turb_report|Turbulence over after %1$s s, peak %2$s g. Report written.|颠簸持续 %1$s 秒，峰值 %2$s g，报告已生成。
cap_turb_secure|Cabin secure %1$s before onset.|颠簸开始前 %1$s 客舱已固定。
cart_name|Cart %1$s|餐车 %1$s
channel_app|App|App
channel_call|Call|电话
channel_sms|SMS|短信
chapter_phone_heat|Phone overheating|手机过热
chapter_turbulence|Turbulence|颠簸
chapter_lavatory|Lavatory|洗手间
chapter_medical|Medical|医疗
chapter_landing|Landing|落地
chapter_deplaning|Deplaning|下机
chapter_evacuation|Evacuation|撤离
check_belts|Belts fastened|安全带已系
check_upright|Seats upright|靠背已调直
check_bins|Bins closed|行李架已关
check_lavatories|Lavatories empty|洗手间无人
check_carts|Carts stowed|餐车已固定
check_equipment|Equipment checked|设备已检查
clean_contact|Disinfect seats near the unwell passenger|不适乘客周围座位消毒
clean_lavs|Lavatories, busiest first|洗手间（使用最多的优先）
clean_unused|Unused seats, quick check|未使用座位快速检查
clean_used|Used seats|已使用座位
crew_phone_note|What one cabin crew member sees on their phone. Each gets only the tasks for their own zone.|一位乘务员手机上看到的内容。每人只收到自己区域的任务。
detail_battery|Battery %1$s °C and rising|电池 %1$s °C，仍在上升
detail_door_armed|Disarm before opening, or the slide will deploy.|开门前先解除预位，否则滑梯会放出。
detail_illness|%1$s seats nearby to disinfect|附近 %1$s 个座位需消毒
detail_lav_belts|Belt sign on and the lavatory is occupied.|安全带灯亮时洗手间有人。
detail_lav_still|Presence detected but no movement. Knock and check.|检测到有人但没有动静，请敲门查看。
detail_no_volunteer|No medical volunteer on board.|机上没有登记的医护志愿者。
detail_seats|%1$s seats: %2$s|%1$s 个座位：%2$s
detail_turbulence|Peak %1$s g|峰值 %1$s g
detail_volunteer|Nearest medical volunteer: %1$s|最近的医护志愿者：%1$s
eq_defibrillator|Defibrillator (AED)|除颤仪（AED）
eq_extinguisher|Fire extinguisher|灭火瓶
eq_first_aid|First aid kit|急救箱
eq_flashlight|Flashlight|手电筒
eq_life_vest|Demo life vest|演示救生衣
eq_megaphone|Megaphone|扩音器
eq_oxygen|Portable oxygen|便携氧气瓶
eq_smoke_hood|Smoke hood|防烟面罩
evac_computing|Simulating three strategies…|正在模拟三种方案…
evac_elapsed|Elapsed|已用时
evac_intro|Same passengers, same doors. Pick what has gone wrong; the shared Kotlin simulator runs three ways of choosing doors.|同样的乘客、同样的舱门。选择出了什么状况，共享 Kotlin 模拟器会用三种选门方式各算一遍。
evac_jump|Jump to the evacuation|跳到撤离
evac_live_idle|No evacuation in progress. The demo ends with a rejected take-off and an evacuation.|当前没有撤离。演示最后一幕是中断起飞和撤离。
evac_live_moves|Moved while already walking|行进中改派出口
evac_live_title|Live evacuation|实时撤离
evac_map_note|Dots are passengers, coloured by the door they were sent to.|圆点是乘客，颜色表示被分配到的出口。
evac_note|Queue model with demo values (walking speed, reaction time, 1.05 s per person per slide). It compares strategies; it does not certify anything.|排队模型，参数为演示值（步速、反应时间、每人每滑梯 1.05 秒）。用于比较方案，不代表适航认证。
evac_out|Out|已撤出
evac_people|%1$s people on board|机上 %1$s 人
evac_per_door|People per door, with guidance|各出口人数（有引导）
evac_predicted|Plan said|计划用时
evac_progress|%1$s of %2$s out|已撤出 %1$s / %2$s
evac_rerouted|Sent past a blocked door|绕开受阻出口的人数
evac_saved|Faster than nearest door|比就近出口快
evac_target|Certification target: everyone out in %1$s with half the exits.|适航要求：只用一半出口，%1$s 内全部撤出。
evac_title|What-if evacuation|撤离推演
goes_to|→ %1$s · %2$s ago|→ %1$s · %2$s 前
handed_over|Handed over|已交还
help_medical|Medical help|医疗求助
help_other|Call crew|呼叫乘务员
help_smoke|Smoke or fire|烟雾或起火
jump_to|Jump to|跳转到
lav_occupied|Occupied|有人
lav_still|No movement|无动静
lav_vacant|Vacant|空闲
layer_activity|Activity|活动
layer_belts|Seat belts|安全带
layer_exits|Exits|出口
left_coming_back|owner coming back|失主正在返回
left_left|Still on board|仍在机上
left_lost_found|Lost and found|失物招领
left_returned|Returned|已归还
left_where|%1$s · owner %2$s|%1$s · 失主 %2$s
legend_away|Empty or away|空座或离座
legend_fastened|Fastened|已系
legend_not_shared|Not shared|未共享
legend_open|Open|未系
log_title|Event log|事件日志
mark_checked|Mark checked|标记已检查
msg_arm|Doors to automatic, cross-check.|各舱门滑梯预位，交叉检查。
msg_disarm|Doors to manual, cross-check.|各舱门滑梯解除预位，交叉检查。
msg_cabin_secure_landing|Cabin secure for landing.|客舱落地准备完毕。
msg_cabin_secure_takeoff|Cabin secure for take-off.|客舱起飞准备完毕。
msg_fd_at_stations|Attention, crew at stations.|注意，乘务员各就各位。
msg_fd_cabin_received|Cabin report received, thank you.|客舱报告收到，谢谢。
msg_fd_descent|Starting descent. Prepare the cabin for landing.|开始下降，请做落地准备。
msg_fd_evacuate|Evacuate, evacuate.|撤离，撤离。
msg_fd_takeoff_seats|Cabin crew, seats for take-off.|乘务员就座准备起飞。
msg_fd_turbulence|%1$s turbulence expected in %2$s. Secure the cabin.|预计 %2$s 后出现%1$s颠簸，请固定客舱。
msg_prepare_departure|Prepare the cabin for departure.|请做起飞准备。
msg_prepare_landing|Prepare the cabin for landing.|请做落地准备。
msg_zone_secure|Zone %1$s secure.|%1$s 区已安全。
no_alerts|No open alerts.|没有未处理的告警。
nothing_for_you|Nothing for you right now.|目前没有你的任务。
nothing_yet|Nothing yet.|暂无。
pax_evacuate|EVACUATE · go to door %1$s|撤离 · 前往 %1$s 门
pax_evacuate_sub|Leave everything. Follow the floor lights. Your door may change if a queue builds up.|不要带行李，跟随地板灯光。如果排队变长，你的出口可能会改变。
pax_fasten|Fasten your seat belt|请系好安全带
pax_fasten_sub|The seat belt sign is on.|安全带指示灯已亮。
pax_help|Call the crew|呼叫乘务员
pax_help_sent|%1$s · sent|%1$s · 已发送
pax_help_sub|Your seat goes with the call, so the right crew member comes.|呼叫会带上你的座位号，由负责的乘务员前来。
pax_left_item|You left something on board|你有物品遗留在机上
pax_left_item_sub|Reply here and the crew at door %1$s will keep it for you.|在这里回复，%1$s 门的乘务员会为你保管。
pax_nearest_exit|Nearest exit|最近出口
pax_phone_temp|Phone temperature|手机温度
pax_privacy|Shared: phone temperature, motion level, seat number. Never: location, contacts, camera, microphone. Sharing stops at the gate.|共享：手机温度、晃动程度、座位号。从不共享：位置、通讯录、摄像头、麦克风。到达登机口即停止共享。
pax_share|Share phone safety data|共享手机安全数据
pax_share_sub|Lets the crew spot an overheating battery and feel turbulence early.|让乘务员及早发现电池过热、感知颠簸。
pax_status|Your flight|你的航班
pax_title|Seat %1$s|座位 %1$s
pax_turbulence|Turbulence ahead. Please stay seated.|前方有颠簸，请留在座位上。
phase_approach|Approach|进近
phase_cruise|Cruise|巡航
phase_descent|Descent|下降
phase_landing|Landing|着陆
phase_parked|Parked at gate|已停靠
phase_rejected|Rejected take-off|中断起飞
phase_stopped|Stopped on runway|跑道上停稳
phase_takeoff|Take-off roll|起飞滑跑
phase_taxi|Taxi in|滑行进位
place_cabin|Cabin|客舱
place_door|Door %1$s|%1$s 门
place_lav|Lavatory %1$s|洗手间 %1$s
place_seat|Seat %1$s|座位 %1$s
plan_belted|Belts: %1$s open, %2$s away from seat|安全带：%1$s 人未系，%2$s 人离座
plan_crew|Crew seated %1$s / %2$s|乘务员就座 %1$s / %2$s
plan_hot_drinks|Stop hot drinks|停止供应热饮
plan_lavs|Lavatories: %1$s occupied|洗手间：%1$s 间有人
plan_park_cart|Park %1$s at row %2$s and latch|%1$s 停在第 %2$s 排并锁定
plan_return_cart|Return %1$s: %2$s rows, %3$s|%1$s 推回：%2$s 排，%3$s
plan_sign_on|Seat belt sign on|打开安全带灯
pocket_book|Book|书
pocket_bottle|Water bottle|水杯
pocket_glasses|Glasses|眼镜
pocket_headphones|Headphones|耳机
pocket_passport|Passport|护照
pocket_phone|Phone|手机
pocket_tablet|Tablet|平板
pocket_wallet|Wallet|钱包
report_cabin|Report cabin secure to the flight deck|向驾驶舱报告客舱安全
report_cleaning|Cleaning plan|清洁计划
report_cleaning_note|Ordered from what the sensors saw. Minutes for a team of 6.|按传感器记录排序，按 6 人团队计时。
report_contact|%1$s seats to disinfect|%1$s 个座位需消毒
report_crew_log|Crew log|乘务日志
report_draft|Draft for %1$s|%1$s 待确认的草稿
report_evacuation|Evacuation time|撤离用时
report_health|Health|健康
report_intro|Written by the rules during the flight, %1$s passengers. Ready before the doors open.|飞行中由规则自动生成，%1$s 位乘客。开门之前就已就绪。
report_lavatories|Lavatory use|洗手间使用
report_lost|Left on board|遗留物品
report_no_incidents|No incident reports.|没有事件报告。
report_no_turbulence|No turbulence.|没有颠簸。
report_nobody_unwell|Nobody reported feeling unwell.|没有乘客报告不适。
report_nothing_left|Nothing left on board.|没有遗留物品。
report_secure_took|Secure in %1$s|%1$s 完成
report_sent|Sent|已发送
report_title|Arrival report|到达交接单
report_turb_line|%1$s s · peak %2$s g|%1$s 秒 · 峰值 %2$s g
report_turb_secure|Secure %1$s before onset · carts %2$s / %3$s · crew seated %4$s|提前 %1$s 固定 · 餐车 %2$s / %3$s · 乘务员就座 %4$s
report_turbulence|Turbulence|颠簸
report_units_minutes|%1$s units · %2$s min|%1$s 处 · %2$s 分钟
report_visits|%1$s visits|%1$s 次
report_wrong_bin|in the wrong bin; the tag still found the owner|放错了行李架，标签仍找到了失主
report_zone|Report my zone secure|报告本区安全
reported_at|Reported at %1$s|%1$s 已报告
role_business|Business|公务舱
role_cart|Cart|餐车
role_mid|Mid cabin|中舱
role_purser|Purser|乘务长
scenario_all|All doors usable|所有出口可用
scenario_fail|Right-side fire, L2 slide fails|右侧起火，L2 滑梯失效
scenario_l2r3|L2 and R3 blocked|L2 和 R3 受阻
scenario_right|Right-side fire|右侧起火
seat_belt|Belt|安全带
seat_door|Nearest door|最近出口
seat_empty|Empty seat|空座
seat_now|Now|当前
secure_landing|Before landing|落地前
secure_takeoff|Before take-off|起飞前
sev_caution|Caution|注意
sev_warning|Warning|警告
strategy_balanced|Balanced at the start|开始时均衡分配
strategy_live|CabinGuard live guidance|CabinGuard 实时引导
strategy_nearest|Nearest door, no guidance|就近出口（无引导）
tab_messages|Messages|消息
tab_tasks|Tasks|任务
tab_zone|My zone|我的区域
task_collect|Collect: %1$s|取回：%1$s
task_hand_over|Hand over: %1$s|交还：%1$s
task_seated|%1$s seated|%1$s 已就座
task_secure_zone|Secure your zone · %1$s|固定本区 · %1$s
task_sit|%1$s: take your seat and fasten your belt|%1$s：回座位并系好安全带
task_tell_fd|Tell the flight deck the cabin is secure|向驾驶舱报告客舱安全
task_zone_ready|Your zone is ready. Report it.|本区已就绪，请报告。
this_phone|This phone · %1$s|这部手机 · %1$s
this_phone_alert|Overheat alert|过热告警
this_phone_battery|Battery temperature|电池温度
this_phone_collecting|collecting…|采集中…
this_phone_motion|Motion|晃动
this_phone_ok|None|无
this_phone_sub|Real sensors of the device you are holding, run through the same shared rules as the demo.|你手中设备的真实传感器，经过与演示相同的共享规则判断。
this_phone_trend|Trend|趋势
this_phone_waiting|Waiting for the first reading…|等待第一次读数…
turb_light|Light|轻度
turb_moderate|Moderate|中度
turb_none|None|无
turb_severe|Severe|重度
turb_onset_in|Onset in|距离颠簸
turb_plan|Needs %1$s, forecast gives %2$s|需要 %1$s，预报提前 %2$s
turb_secure_ahead|Secure before onset|颠簸前已固定
turb_title|Turbulence|颠簸
who_all_crew|All crew|全体乘务员
who_flight_deck|Flight deck|驾驶舱
zone_aft|Aft|后部
zone_forward|Forward|前部
zone_mid|Mid, over wing|中部（机翼上方）
zone_grid_note|Your seats: green fastened, amber open, grey empty.|本区座位：绿色已系，黄色未系，灰色空座。
zone_seated|Seated|已就座
zone_title|Zone %1$s · rows %2$s|%1$s 区 · 第 %2$s 排
zones_reported|%1$s of 8 zones reported|8 个区已报告 %1$s 个
twin_hint|Drag to turn, pinch or +/− to zoom, tap a seat for details. Alerts have a Show button that flies the camera there.|拖动旋转，双指或 +/− 缩放，点座位看详情。告警卡片上的“定位”会让镜头飞过去。
view_orbit|3D|3D
view_top|Top|俯视
view_side|Side|侧视
locate|Show|定位
class_business|Business|公务舱
class_premium|Premium economy|高端经济舱
class_economy|Economy|经济舱
app_subtitle|Cabin safety platform|客舱安全平台
aircraft_label|Aircraft|飞机
aircraft_name|Airbus A350-900|空客 A350-900
cabin_label|Cabin|客舱
cabin_config|312 seats: 32 business · 24 premium economy · 256 economy · 8 lavatories · 8 doors|312 座：公务舱 32 · 高端经济舱 24 · 经济舱 256 · 8 间洗手间 · 8 个舱门
header_live|Operations · live|运行 · 实时
footer_note|Simulated flight with compressed time. All sensing is anonymous: seats, not names; no cameras, no microphones.|模拟航班，时间经过压缩。所有感知都是匿名的：只有座位，没有姓名；没有摄像头，没有麦克风。
group_monitor|Monitor|监控
group_cabin|Cabin systems|客舱系统
group_service|Service|服务
group_crew_devices|Crew devices|乘务设备
page_overview|Cabin overview|客舱总览
page_alerts|Crew alerts|乘务告警
page_turbulence|Turbulence watch|颠簸监测
page_report|Arrival report|到达交接单
page_lavatories|Lavatories|洗手间
page_doors|Doors & evacuation|舱门与撤离
page_climate|Cabin climate|客舱环境
page_hygiene|Hygiene|卫生
page_belongings|Belongings|随身物品
page_meals|Meal service|餐饮服务
page_blankets|Blankets|毯子
page_passenger|Passenger app|乘客应用
page_fap|Attendant panel|乘务控制面板
page_crew_phone|Crew phone|乘务员手机
belts_off_long|Seat belt sign off|安全带指示灯已熄灭
demo_pause|Pause demo|暂停演示
demo_play|Play demo|继续演示
demo_restart|Restart|重新开始
on|On|开
off|Off|关
close|Close|关闭
details|Details|详情
show_on_twin|Show on the twin|在数字孪生上显示
try_it|Try it:|试一试：
intro_title|One live safety picture of every seat, door and lavatory|一张实时画面，看清每个座位、舱门和洗手间的安全状态
intro_body|Today the crew find problems by walking the aisle or waiting for a call button. CabinGuard combines the sensors a modern cabin can carry (seat belts, seat pads, lavatory radar, door switches, bins) with the phones the passengers already carry, and tells the crew where to go first. Jump straight to a scene:|现在乘务员要靠巡视过道或等乘客按呼叫铃才能发现问题。CabinGuard 把现代客舱可以装的传感器（安全带、座垫、洗手间雷达、舱门开关、行李架）和乘客自己的手机结合起来，告诉乘务员先去哪里。直接跳到某个场景：
intro_hide|Hide this introduction|隐藏这段介绍
intro_watch|Watch ▶|观看 ▶
intro_t1_k|Turbulence|颠簸
intro_t1_v|Before the bumps|颠簸之前
intro_t1_d|Service stopped, carts braked, every crew member seated; the cabin-secure report goes to the flight deck by itself.|服务已停、餐车已刹、乘务员全部就座；“客舱已固定”报告自动发给驾驶舱。
intro_t2_k|Lavatory|洗手间
intro_t2_v|30 s|30 秒
intro_t2_d|Someone who collapses in an unlocked lavatory is found by the presence radar, not by chance.|有人在没锁门的洗手间里晕倒，靠人体雷达发现，而不是碰运气。
intro_t3_k|Belongings|随身物品
intro_t3_v|At the door|走到舱门时
intro_t3_d|The owner gets a text the moment they leave without their tablet or bag.|物主忘了平板或包一走出舱门，就会收到短信。
intro_t4_k|Evacuation|紧急撤离
intro_t4_d|Fire on the right: balanced doors with live re-routing, against everyone running to the nearest door.|右侧起火：均衡分配舱门并实时改道，对比每人都跑向最近的舱门。
intro_evac_value|%1$s vs %2$s|%1$s 对 %2$s
twin_title|Cabin digital twin|客舱数字孪生
twin_subtitle|A350-900, 312 seats, %1$s phones sharing, 8 lavatories, live|A350-900，312 个座位，%1$s 部手机共享，8 间洗手间，实时
twin_show|Show|显示
twin_people|People|乘客
twin_spin|Auto-rotate|自动旋转
tour_label|Guided demo|导览演示
layer_phones|Phones|手机
section_all|Whole aircraft|全机
section_all_sub|A350-900 · 312 seats · 4 cabins|A350-900 · 312 座 · 4 个客舱
section_sub|%1$s seats · %2$s · rows %3$s–%4$s|%1$s 座 · %2$s · 第 %3$s–%4$s 排
section_on_board|%1$s on board|机上 %1$s 人
section_alerts|%1$s alerts|%1$s 条告警
section_y1|Economy, forward|经济舱前段
section_y2|Economy, aft|经济舱后段
zone_phones|%1$s phones|%1$s 部手机
turb_calm|Calm|平稳
turb_quiet|No turbulence right now.|目前没有颠簸。
hud_altitude|Altitude|高度
hud_ft|ft|英尺
hud_gear|Gear|起落架
vs_level|Level|平飞
vs_descending|Descending|下降中
vs_ground|On the ground|在地面
legend_sharing|Sharing|共享中
legend_call|Passenger call|乘客呼叫
legend_severe|Severe turbulence|严重颠簸
legend_lav_vacant|Lavatory vacant|洗手间空闲
legend_lav_occupied|Lavatory occupied|洗手间有人
legend_door|Door / exit|舱门 / 出口
legend_cart|Service cart|服务餐车
legend_crew|Crew: navy uniform, red scarf or tie (purser gold); floor ring = cyan working · green seated · amber standing in turbulence|乘务员：藏青色制服，红色丝巾或领带（乘务长为金色）；地面圆环 = 青色工作中 · 绿色已就座 · 琥珀色颠簸中站立
kpi_sensors|Sensors online|在线传感器
kpi_sensors_sub|%2$s of %1$s seats|占 %1$s 个座位的 %2$s
kpi_warnings|Open warnings|未处理的警告
kpi_warnings_sub|immediate action|需立即处理
kpi_cautions|Open cautions|未处理的注意
kpi_cautions_sub|awareness, possible action|需留意，可能要处理
kpi_lavs|Lavatories occupied|有人的洗手间
kpi_lavs_locked|all occupied lavatories locked|所有有人的洗手间都已上锁
kpi_lavs_unlocked|%1$s occupied but not locked|%1$s 间有人但未上锁
kpi_ack|Mean time to acknowledge|平均确认时间
kpi_ack_none|no acknowledgements yet|尚无确认记录
kpi_ack_sub|over %1$s acknowledged alerts|基于 %1$s 条已确认的告警
activity_title|What passengers are doing|乘客在做什么
activity_sub|worked out from seat signals, no cameras · the crew see the activity, never what is on a screen|根据座椅信号推断，无摄像头 · 乘务员只看到活动类型，绝看不到屏幕内容
activity_sleeping|%1$s asleep|%1$s 人在睡觉
activity_dnd|%1$s do not disturb|%1$s 人请勿打扰
activity_recline|Seats|座椅
activity_recline_v|%1$s reclined · %2$s trays down|%1$s 个靠背放倒 · %2$s 个小桌板放下
activity_signals|Signals: entertainment screen on, off or playing · reading light · recline · tray table · laptop on the power socket · how still the seat is · the do-not-disturb button. Passengers can stop sharing in the app; recline and tray table are always shared for take-off and landing.|信号：娱乐屏幕开、关或播放中 · 阅读灯 · 靠背角度 · 小桌板 · 笔记本电脑使用电源插座 · 座椅有多安静 · 请勿打扰按钮。乘客可在应用中停止共享；起飞和着陆时，靠背和小桌板状态始终共享。
table_cabin|Cabin|客舱
table_on_board|On board|机上
table_other|Other|其他
queue_title|Alert queue|告警队列
queue_open|%1$s open|%1$s 条未处理
queue_new|new|新
turb_chart_title|Turbulence, last 2 minutes|颠簸，最近 2 分钟
turb_chart_sub|peak per zone|各区域峰值
chart_now|now|现在
sim_title|Simulation|模拟
sim_chapters|Jump to any chapter of the flight:|跳到航班的任意章节：
sim_selected|From the selected seat:|从所选座位：
sim_medical|Medical call|医疗呼叫
sim_call|Call button|呼唤铃
sim_pick_seat|Tap a seat on the twin first.|请先在数字孪生上点一个座位。
belts_title|Seat belts|安全带
belts_sign_on_note|Buckle switch and seat mat in every seat. The sign is on: open belts are cautions.|每个座位都有安全带扣开关和座垫传感器。指示灯已亮：未系安全带即为“注意”。
belts_sign_off_note|Buckle switch and seat mat in every seat. The sign is off: shown for awareness only.|每个座位都有安全带扣开关和座垫传感器。指示灯已熄灭：仅供了解。
belts_share|Fastened, of seated passengers|已就座乘客中系好安全带的比例
belts_detail|%1$s seated of %2$s on board · %3$s away from seat · %4$s seats empty|在机 %2$s 人中 %1$s 人就座 · %3$s 人离座 · %4$s 个空座
belts_by_zone|By zone|按区域
belts_open_n|Not fastened (%1$s)|未系（%1$s）
belts_open_note|Tap a seat to find it on the twin.|点座位可在数字孪生上找到它。
log_all|All|全部
log_alerts|Alerts|告警
log_acked|Acknowledged: %1$s|已确认：%1$s
log_escalated|Escalated: %1$s|已升级：%1$s
log_resolved|Resolved: %1$s|已解决：%1$s
log_info|Info|信息
log_lav|Lavatory|洗手间
messages_title|Messages|消息
secure_title|Cabin secure check|客舱固定检查
secure_none|No check running. Before take-off, landing and turbulence each zone reports here.|目前没有检查。起飞、着陆和颠簸前，各区域会在这里报告。
coverage_title|Monitoring coverage|监测覆盖
coverage_area|Area|区域
coverage_sensing|Sensing|感知
coverage_units|Units|数量
coverage_online|Online|在线
coverage_alerts|Alerts|告警
coverage_phones|Passenger phones|乘客手机
coverage_belts|Buckle switch + seat mat|安全带扣开关 + 座垫
coverage_lavs|Radar + door contact + lock|雷达 + 门磁 + 门锁
coverage_zones|Turbulence zones|颠簸区域
coverage_consensus|Phone consensus|手机共识
seat_class|Class|舱位
seat_zone|Zone|区域
seat_activity|Activity|活动
seat_recline|Seat|座椅
seat_reclined|Reclined|靠背放倒
seat_upright|Upright|靠背直立
seat_tray_down|tray down|小桌板放下
seat_tray_up|tray stowed|小桌板收起
seat_sensing|Sharing sensors|共享传感器
seat_motion|Motion|晃动
seat_start_sharing|Start sharing|开始共享
seat_stop_sharing|Stop sharing|停止共享
alerts_page_sub|Each alert arrives with its location and nearest door, often before anyone presses a call button. Show flies the twin camera to it.|每条告警都附带位置和最近的舱门，往往在任何人按呼叫铃之前就已发出。点“定位”会让数字孪生的镜头飞过去。
turb_page_sub|Forecasts from the flight deck · live motion from passenger phones · brake and position sensors on the carts · crew devices|驾驶舱的预报 · 乘客手机的实时晃动 · 餐车的刹车和位置传感器 · 乘务员设备
carts_title|Service carts|服务餐车
carts_none|No carts in the aisle.|过道里没有餐车。
cart_braked|Braked|已刹车
cart_returning|Returning to galley|正在返回厨房
cart_serving|Serving|服务中
cart_stowed|Stowed in galley|已收进厨房
cart_row|at row %1$s|在第 %1$s 排
lav_sensing|Presence radar + door contact + lock, detected even when the door is not locked. Tap a lavatory to find it on the twin.|人体雷达 + 门磁 + 门锁，门没锁也能检测到。点洗手间可在数字孪生上找到它。
lav_how_title|How occupancy is detected|如何检测有人
lav_how_body|Today the occupied sign depends only on the door lock. Someone who does not lock the door, or who collapses inside, is invisible to the crew. CabinGuard fuses three sensors in every lavatory: the existing lock switch, a door contact, and a 60 GHz presence radar that reports only nobody, moving or still. It notices a still person by breathing-level motion. No camera, no microphone, no image of any kind.|现在“有人”指示只取决于门锁。没锁门的人，或在里面晕倒的人，乘务员都看不到。CabinGuard 在每间洗手间融合三种传感器：现有的门锁开关、门磁，以及 60 GHz 人体存在雷达，它只上报无人、移动或静止。通过呼吸级别的微动也能发现静止不动的人。没有摄像头，没有麦克风，不采集任何图像。
lav_lock|Lock|门锁
lav_radar|Radar|雷达
lav_result|Result|结果
lav_locked|locked|已锁
lav_not_locked|not locked|未锁
lav_moving|moving|移动
lav_any|any|任意
lav_unlocked|Occupied, not locked|有人，未上锁
lav_still_30|still ≥ 30 s (demo)|静止 ≥ 30 秒（演示）
lav_check_inside|CAUTION: check on occupant|注意：查看里面的人
lav_in_turbulence|present in turbulence|颠簸时有人
lav_back_to_seat|CAUTION: return to seat|注意：请回座位
lav_smoke|Smoke detector|烟雾探测器
lav_thresholds_note|A real system would use longer, configurable thresholds; these are shortened so the demo moves.|真实系统会使用更长、可配置的阈值；这里缩短是为了让演示节奏快一些。
doors_title|Doors|舱门
doors_airborne_note|In flight every door must be armed. Tap a door to find it on the twin.|飞行中所有舱门都必须预位。点舱门可在数字孪生上找到它。
doors_ground_note|An armed door deploys its slide when it is opened. CabinGuard mirrors the armed state of every door, checks it against the flight phase, and warns before an armed door is opened at the gate.|预位状态的舱门一打开就会弹出滑梯。CabinGuard 同步每个舱门的预位状态，与飞行阶段核对，并在登机口打开预位舱门之前发出警告。
door_crew|Crew at %1$s|%1$s 号位乘务员
climate_sub|Temperature and humidity from fixed zone sensors; cabin pressure from barometers in passenger phones. Thresholds are demo values.|温度和湿度来自固定的区域传感器；座舱压力来自乘客手机内置的气压计。阈值为演示值。
climate_ok|Comfortable|舒适
climate_check|Check|需检查
climate_line|Humidity %1$s · CO2 %2$s ppm · %3$s people|湿度 %1$s · CO2 %2$s ppm · %3$s 人
climate_altitude|Cabin altitude|座舱高度
climate_barometers|median of %1$s phone barometers|取 %1$s 部手机气压计的中位数
climate_how_title|Why not use the phones for temperature?|为什么不用手机测温度？
climate_how_body|A phone cannot measure air temperature: its own battery warms it. So temperature, humidity and CO2 come from fixed zone sensors, while cabin altitude comes from many phone barometers, where the median cancels out any one bad reading. Cabin altitude is the height that matches the air pressure inside; the A350 keeps it near 6,000 ft in cruise, with 8,000 ft as the normal limit. Comfort band 21–25 °C; CO2 above 1,500 ppm is flagged.|手机测不了空气温度，因为它自己的电池会让它发热。所以温度、湿度和 CO2 来自固定的区域传感器；座舱高度则来自许多部手机的气压计，取中位数可抵消单个读数的误差。座舱高度是与舱内气压相对应的高度；A350 巡航时保持在约 6,000 英尺，正常上限为 8,000 英尺。舒适范围 21–25 °C；CO2 超过 1,500 ppm 会被标记。
hygiene_sub|No sensor can see a virus in flight. CabinGuard watches the signals it can measure and plans the cleaning from them.|飞行中没有传感器能识别病毒；CabinGuard 监测能测量的信号，并据此安排清洁。
hygiene_after_landing|The cleaning plan is written after landing.|消毒计划在落地后生成。
belongings_sub|A pressure pad in every seat-back pocket · weight, latch and RFID reader in every bin · a tag on every cabin bag|每个座椅背后口袋都有压力垫 · 每个行李架都有称重传感器、锁扣开关和 RFID 读取器 · 每件手提行李都有标签
belongings_none_yet|Nothing left behind so far. Items show up here when the owner leaves the aircraft without them.|目前没有遗留物品。物主离机而物品还在时，会显示在这里。
belongings_how_title|How a bag finds its owner|包如何与物主对应
belongings_how_body|At the gate, scanning the boarding pass prints a cabin-bag tag with flight, seat and tag number as text and a QR code, plus an RFID chip. On board, each bin reads the tags inside it, even a bag pushed three rows away. At the door, the seat sensors see the passenger stand up and the door counter sees them leave. If their tagged bag or pocket item is still on board, the crew at that door get a prompt and the passenger gets an app message, a text, then a call.|在登机口扫描登机牌时打印手提行李标签：以文字和二维码印上航班号、座位号和标签号，同一张标签里还有 RFID 芯片。在机上，每个行李架读取里面的标签，放在三排之外的包也能对应到座位。在舱门，座椅传感器看到乘客起身，舱门计数器看到他离开。如果他的标签物品或口袋物品仍在机上，该舱门的乘务员会收到提示，乘客会收到应用消息、短信，随后是电话。
meals_sub|Passengers choose meals and drinks in the app before service. Service pauses by itself whenever the seat belt sign comes on.|乘客在服务前通过应用选择餐食和饮料。只要安全带指示灯亮起，服务就自动暂停。
meals_carts|Carts in the aisle|过道中的餐车
meals_trays|Tray tables down|放下的小桌板
meals_dnd|Do not disturb|请勿打扰
meals_note|Each cart is loaded from the orders of the rows it serves; the crew see the orders of the next rows as the cart moves.|每辆餐车按所服务各排的点单装载，餐车移动时乘务员能看到后面几排的订单。
blankets_sub|Requests from the app and the call button, grouped into one trip per galley. Sleeping passengers are found from the seat, not from a camera.|来自应用和呼叫铃的请求，按厨房合并为一趟。熟睡的乘客由座椅识别，而不是摄像头。
blankets_sleeping|%1$s asleep|%1$s 人在睡觉
blankets_none|Nobody asleep in this cabin.|这个客舱没有人在睡觉。
blankets_note|⊘ means do not disturb: the crew leave a blanket on the armrest without waking them.|⊘ 表示请勿打扰：乘务员会把毯子放在扶手上，不叫醒乘客。
fap_sub|The touch screen already at the door for lights, temperature and calls. CabinGuard only adds safety pages to it; no new screen is needed.|舱门处原有的触摸屏，本来就用来控制灯光、温度和呼叫；CabinGuard 只是在上面增加安全页面，不需要新屏幕。
fap_status|Status|状态
fap_phase|Flight phase|飞行阶段
fap_belt_sign|Seat belt sign|安全带指示灯
fap_critical|Critical phase (quiet cabin)|关键阶段（静默客舱）
fap_cabin_ready|Cabin ready reported|已报告客舱准备好
fap_lights|Cabin lights|客舱灯光
fap_night|Night|夜间
fap_bright|Bright|明亮
fap_crew|Cabin crew|客舱乘务员
fap_crew_line|%1$s alerts · %2$s items checked|%1$s 条告警 · 已检查 %2$s 项设备
vs_climbing|Climbing|爬升中
vs_rate|%1$s ft/min|%1$s 英尺/分
sys_vs|Vertical speed|垂直速度
sys_gs|Ground speed|地速
sys_kt|%1$s kt|%1$s 节
sys_mach|Mach|马赫数
sys_oat|Outside air|外部气温
sys_cabin_alt|Cabin altitude|座舱高度
sys_cabin_rate|Cabin rate|座舱高度变化
sys_gear_transit|TRANSIT|收放中
sys_gear_transit_sub|In transit|正在收放
lav_door_side|Door %1$s %2$s|%1$s 门 %2$s
chk_bins_ok|Overhead bins latched|行李架已锁好
chk_upright_ok|Seat backs upright, trays stowed|靠背已调直，小桌板已收起
climate_overview_sub|12 zone sensors and passenger phone barometers|12 个区域传感器和乘客手机气压计
climate_rh_line|Humidity %1$s · no complaints|湿度 %1$s · 无投诉
climate_cab_title|Cabin altitude · humidity|座舱高度 · 湿度
climate_cab_line|%1$s phone barometers · humidity %2$s|%1$s 个手机气压计 · 湿度 %2$s
sys_title|Aircraft systems|飞机系统
sys_sub|Simulated avionics, values update live; flight time is compressed for the demo|模拟航电数据，数值实时变化；演示中飞行时间经过压缩
sys_belt_line|10,000 ft: seat belts|10,000 英尺：系安全带
sys_five_min|−5 min|−5 分钟
sys_engines|Engines · Rolls-Royce Trent XWB|发动机 · 罗尔斯·罗伊斯 Trent XWB
sys_engine_n1|Engine %1$s N1 %2$s|%1$s 号发动机 N1 %2$s
sys_thrust|%1$s thrust · fans shown turning in the twin|%1$s推力 · 数字孪生中风扇在转动
sys_reverse|Reverse thrust after touchdown|接地后反推
sys_gear_nose|Nose|前起落架
sys_gear_left|Left main|左主起落架
sys_gear_right|Right main|右主起落架
sys_gear_up|UP|收上
sys_gear_down|DOWN|放下
sys_gear_up_locked|Up and locked|收上锁定
sys_gear_down_locked|Down and locked: three green|放下锁定：三个绿灯
chk_title|Landing checks (active on descent)|着陆检查（下降时启用）
chk_ready|Cabin ready for landing|客舱已做好着陆准备
chk_belt_sign|Seat belt sign on|安全带指示灯亮
chk_bins|Overhead bins latched (%1$s open)|行李架已锁好（%1$s 个未关）
chk_upright|Seat backs upright, trays stowed (%1$s reclined, %2$s down)|靠背已调直，小桌板已收起（%1$s 个后躺，%2$s 个小桌板放下）
chk_seated|Seated with belts fastened (%1$s open, %2$s not seated)|已就座并系好安全带（%1$s 个未系，%2$s 人不在座位）
chk_lavs|Lavatories empty (radar, %1$s occupied)|洗手间无人（雷达，%1$s 间有人）
chk_warnings|No open warnings|没有未处理的警告
chk_service|Meal service finished|餐饮服务已结束
chk_gear|Landing gear down|起落架已放下
chk_ok|OK|正常
chk_pending|PENDING|待完成
layer_climate|Cabin climate|客舱环境
layer_hygiene|Hygiene|卫生
layer_items|Belongings|随身物品
legend_cool|Below 21 °C|低于 21 °C
legend_warm|Above 25 °C|高于 25 °C
legend_unwell|Unwell|身体不适
legend_contact|Contact seats|接触区座位
legend_item_left|Item left behind|有遗留物品
belts_on_short|Belts on|安全带灯亮
belts_off_short|Belts off|安全带灯灭
demo_pause_short|Pause|暂停
demo_play_short|Play|继续
"""
import os, sys
root = sys.argv[1]
rows = [l.split('|') for l in T.strip().split('\n')]
for r in rows: assert len(r) == 3, r
keys = [r[0] for r in rows]
assert len(keys) == len(set(keys)), [k for k in keys if keys.count(k) > 1]
def esc(v):
    return v.replace('&', '&amp;').replace('<', '&lt;').replace("'", "\\'")
for i, d in [(1, 'values'), (2, 'values-zh')]:
    p = os.path.join(root, 'composeApp/src/commonMain/composeResources', d)
    os.makedirs(p, exist_ok=True)
    with open(os.path.join(p, 'strings.xml'), 'w') as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n')
        for r in rows: f.write(f'    <string name="{r[0]}">{esc(r[i])}</string>\n')
        f.write('</resources>\n')
print(len(rows), 'strings written')

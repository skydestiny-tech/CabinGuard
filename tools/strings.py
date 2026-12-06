# Source of truth for the UI strings: key | English | Chinese. Run: python3 tools/strings.py . (writes values/ and values-zh/strings.xml)
# key | English | Chinese
T = r"""
app_tagline|Cabin active safety · one shared Kotlin core on Android, desktop and web|客舱主动安全 · 一套共享 Kotlin 核心，运行在 Android、桌面和网页
nav_cabin|Cabin|客舱
nav_crew|Crew phone|乘务员手机
nav_passenger|Passenger|乘客
nav_evacuation|Evacuation|撤离
nav_report|Arrival report|落地报告
acknowledge|Acknowledge|确认
acknowledged|Acknowledged|已确认
done|Done|完成
held|held until the critical phase ends|关键阶段结束后再推送
held_count|%1$s non-safety alerts held until the critical phase ends|%1$s 条非安全提醒暂缓，关键阶段结束后推送
act_away|Away from seat|离座
act_eating|Eating|用餐
act_laptop|On laptop|使用电脑
act_phone|On phone|看手机
act_reading|Reading|阅读
act_resting|Resting|休息
act_sleeping|Sleeping|睡觉
act_watching|Watching a film|看电影
activity_note|Inferred in the seat from belt, recline, screen and motion. No camera, no microphone.|由座椅根据安全带、靠背、屏幕和动作推断。没有摄像头，没有麦克风。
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
belts_off|Seat belt sign off|安全带灯灭
cabin_ready|Cabin ready at %1$s|%1$s 客舱准备完毕
cabin_twin_title|Cabin twin · A350-900, 312 seats|客舱孪生 · A350-900，312 座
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
disclaimer|Concept demo with simulated sensors. Not certified equipment: real procedures always come first.|概念演示，传感器为模拟数据。非适航认证设备，一切以实际程序为准。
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
feet|%1$s ft|%1$s 英尺
goes_to|→ %1$s · %2$s ago|→ %1$s · %2$s 前
handed_over|Handed over|已交还
help_medical|Medical help|医疗求助
help_other|Call crew|呼叫乘务员
help_smoke|Smoke or fire|烟雾或起火
jump_to|Jump to|跳转到
lav_occupied|Occupied|有人
lav_still|No movement|无动静
lav_vacant|Vacant|无人
layer_activity|Activity|活动
layer_belts|Belts|安全带
layer_exits|Exits|出口
layer_heat|Device heat|设备温度
left_coming_back|owner coming back|失主正在返回
left_left|Still on board|仍在机上
left_lost_found|Lost and found|失物招领
left_returned|Returned|已归还
left_where|%1$s · owner %2$s|%1$s · 失主 %2$s
legend_away|Empty or away|空座或离座
legend_fastened|Fastened|已系
legend_normal|Normal|正常
legend_not_shared|Not shared|未共享
legend_open|Open|未系
log_title|Messages and log|消息与日志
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
pause|Pause|暂停
play|Play|播放
restart|Restart|从头开始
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
report_title|Arrival report|落地报告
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
safety_only|Critical phase: safety alerts only|关键阶段：只推送安全告警
scenario_all|All doors usable|所有出口可用
scenario_fail|Right-side fire, L2 slide fails|右侧起火，L2 滑梯失效
scenario_l2r3|L2 and R3 blocked|L2 和 R3 受阻
scenario_right|Right-side fire|右侧起火
seat_assist|Needs help|需要协助
seat_belt|Belt|安全带
seat_crew|Crew|负责乘务员
seat_door|Nearest door|最近出口
seat_empty|Empty seat|空座
seat_now|Now|当前
seat_phone|Phone|手机
seat_title|Seat %1$s · %2$s|座位 %1$s · %2$s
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
zone_aft|Aft|后舱
zone_forward|Forward|前舱
zone_mid|Mid|中舱
zone_grid_note|Your seats: green fastened, amber open, grey empty.|本区座位：绿色已系，黄色未系，灰色空座。
zone_seated|Seated|已就座
zone_title|Zone %1$s · rows %2$s|%1$s 区 · 第 %2$s 排
zones_reported|%1$s of 8 zones reported|8 个区已报告 %1$s 个
twin_3d|3D twin|3D 孪生
twin_2d|Seat map|座位图
twin_reset|Reset|复位
twin_hint|Drag to turn, pinch or +/− to zoom, tap a seat for details. Alerts have a Show button that flies the camera there.|拖动旋转，双指或 +/− 缩放，点座位看详情。告警卡片上的“定位”会让镜头飞过去。
view_orbit|Orbit|环绕
view_top|Top|俯视
view_side|Side|侧视
locate|Show|定位
class_business|Business|公务舱
class_premium|Premium economy|超级经济舱
class_economy|Economy|经济舱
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

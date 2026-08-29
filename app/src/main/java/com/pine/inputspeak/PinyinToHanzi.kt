package com.pine.inputspeak

/**
 * 拼音转汉字映射类。
 * 不考虑同音字 — 每个「拼音+声调」只映射到最常用的一个汉字。
 *
 * 用法：
 *   val converter = PinyinToHanzi()
 *   converter.convert("qing", 2)  // → "晴"
 *   converter.convert("qing2")    // → "晴"
 *   converter.toHanzi("qing2")    // → "晴" (单例)
 *
 * 声调：
 *   1 = 阴平(¯)   2 = 阳平(ˊ)   3 = 上声(ˇ)   4 = 去声(ˋ)   5 = 轻声
 */
class PinyinToHanzi {

    companion object {
        /** 全局单例 */
        val instance: PinyinToHanzi by lazy { PinyinToHanzi() }
    }

    /**
     * 核心映射表：key = "拼音+声调数字"（如 "qing2"），value = 最常用汉字。
     * 按声母分组排列，便于维护。
     */
    private val map: Map<String, String> = buildMap {

        // ── A ──
        put("a1", "啊"); put("a2", "啊"); put("a3", "啊"); put("a4", "啊")
        put("ai1", "哀"); put("ai2", "癌"); put("ai3", "矮"); put("ai4", "爱")
        put("an1", "安"); put("an3", "俺"); put("an4", "按")
        put("ang1", "肮"); put("ang2", "昂"); put("ang4", "盎")
        put("ao1", "凹"); put("ao2", "熬"); put("ao3", "袄"); put("ao4", "奥")

        // ── B ──
        put("ba1", "八"); put("ba2", "拔"); put("ba3", "把"); put("ba4", "爸")
        put("bai1", "掰"); put("bai2", "白"); put("bai3", "百"); put("bai4", "败")
        put("ban1", "班"); put("ban3", "板"); put("ban4", "半")
        put("bang1", "帮"); put("bang3", "绑"); put("bang4", "棒")
        put("bao1", "包"); put("bao2", "薄"); put("bao3", "保"); put("bao4", "报")
        put("bei1", "杯"); put("bei3", "北"); put("bei4", "被")
        put("ben1", "奔"); put("ben3", "本"); put("ben4", "笨")
        put("beng1", "崩"); put("beng2", "甭"); put("beng3", "绷"); put("beng4", "蹦")
        put("bi1", "逼"); put("bi2", "鼻"); put("bi3", "笔"); put("bi4", "必")
        put("bian1", "边"); put("bian3", "扁"); put("bian4", "变")
        put("biao1", "标"); put("biao3", "表"); put("biao4", "鳔")
        put("bie1", "憋"); put("bie2", "别"); put("bie3", "瘪"); put("bie4", "别")
        put("bin1", "宾"); put("bin4", "殡")
        put("bing1", "冰"); put("bing3", "饼"); put("bing4", "病")
        put("bo1", "波"); put("bo2", "博"); put("bo3", "跛"); put("bo4", "薄")
        put("bu1", "不"); put("bu2", "不"); put("bu3", "补"); put("bu4", "不")

        // ── C ──
        put("ca1", "擦"); put("ca3", "礤")
        put("cai1", "猜"); put("cai2", "才"); put("cai3", "采"); put("cai4", "菜")
        put("can1", "餐"); put("can2", "残"); put("can3", "惨"); put("can4", "灿")
        put("cang1", "仓"); put("cang2", "藏")
        put("cao1", "操"); put("cao2", "曹"); put("cao3", "草")
        put("ce4", "册")
        put("cen1", "参"); put("cen2", "岑")
        put("ceng1", "噌"); put("ceng2", "层"); put("ceng4", "蹭")
        put("cha1", "差"); put("cha2", "查"); put("cha3", "叉"); put("cha4", "差")
        put("chai1", "拆"); put("chai2", "柴"); put("chai4", "瘥")
        put("chan1", "掺"); put("chan2", "缠"); put("chan3", "产"); put("chan4", "颤")
        put("chang1", "昌"); put("chang2", "长"); put("chang3", "厂"); put("chang4", "唱")
        put("chao1", "超"); put("chao2", "朝"); put("chao3", "吵"); put("chao4", "炒")
        put("che1", "车"); put("che3", "扯"); put("che4", "彻")
        put("chen1", "琛"); put("chen2", "陈"); put("chen3", "碜"); put("chen4", "趁")
        put("cheng1", "称"); put("cheng2", "成"); put("cheng3", "逞"); put("cheng4", "秤")
        put("chi1", "吃"); put("chi2", "迟"); put("chi3", "尺"); put("chi4", "赤")
        put("chong1", "充"); put("chong2", "虫"); put("chong3", "宠"); put("chong4", "冲")
        put("chou1", "抽"); put("chou2", "愁"); put("chou3", "丑"); put("chou4", "臭")
        put("chu1", "出"); put("chu2", "除"); put("chu3", "楚"); put("chu4", "处")
        put("chuai1", "揣"); put("chuai3", "揣"); put("chuai4", "踹")
        put("chuan1", "穿"); put("chuan2", "传"); put("chuan3", "喘"); put("chuan4", "串")
        put("chuang1", "窗"); put("chuang2", "床"); put("chuang3", "闯"); put("chuang4", "创")
        put("chui1", "吹"); put("chui2", "垂")
        put("chun1", "春"); put("chun2", "纯"); put("chun3", "蠢")
        put("chuo1", "戳"); put("chuo4", "绰")
        put("ci1", "疵"); put("ci2", "词"); put("ci3", "此"); put("ci4", "次")
        put("cong1", "聪"); put("cong2", "从")
        put("cou4", "凑")
        put("cu1", "粗"); put("cu4", "醋")
        put("cuan1", "蹿"); put("cuan2", "攒"); put("cuan4", "窜")
        put("cui1", "催"); put("cui3", "璀"); put("cui4", "脆")
        put("cun1", "村"); put("cun2", "存"); put("cun3", "忖"); put("cun4", "寸")
        put("cuo1", "搓"); put("cuo2", "矬"); put("cuo3", "撮"); put("cuo4", "错")

        // ── D ──
        put("da1", "搭"); put("da2", "答"); put("da3", "打"); put("da4", "大")
        put("dai1", "呆"); put("dai3", "歹"); put("dai4", "带")
        put("dan1", "单"); put("dan3", "胆"); put("dan4", "但")
        put("dang1", "当"); put("dang3", "挡"); put("dang4", "当")
        put("dao1", "刀"); put("dao2", "倒"); put("dao3", "岛"); put("dao4", "到")
        put("de1", "的"); put("de2", "得"); put("de4", "的")
        put("dei3", "得")
        put("deng1", "灯"); put("deng3", "等"); put("deng4", "邓")
        put("di1", "低"); put("di2", "敌"); put("di3", "底"); put("di4", "地")
        put("dian1", "颠"); put("dian3", "点"); put("dian4", "电")
        put("diao1", "雕"); put("diao3", "屌"); put("diao4", "掉")
        put("die1", "爹"); put("die2", "叠")
        put("ding1", "丁"); put("ding2", "盯"); put("ding3", "顶"); put("ding4", "定")
        put("diu1", "丢")
        put("dong1", "东"); put("dong3", "懂"); put("dong4", "动")
        put("dou1", "都"); put("dou3", "抖"); put("dou4", "豆")
        put("du1", "都"); put("du2", "读"); put("du3", "赌"); put("du4", "度")
        put("duan1", "端"); put("duan3", "短"); put("duan4", "段")
        put("dui1", "堆"); put("dui3", "怼"); put("dui4", "对")
        put("dun1", "吨"); put("dun3", "盹"); put("dun4", "顿")
        put("duo1", "多"); put("duo2", "夺"); put("duo3", "躲"); put("duo4", "垛")

        // ── E ──
        put("e1", "阿"); put("e2", "额"); put("e3", "恶"); put("e4", "饿")
        put("ei1", "诶"); put("ei2", "诶"); put("ei3", "诶"); put("ei4", "诶")
        put("en1", "恩"); put("en4", "摁")
        put("eng1", "鞥")
        put("er2", "儿"); put("er3", "耳"); put("er4", "二")

        // ── F ──
        put("fa1", "发"); put("fa2", "罚"); put("fa3", "法"); put("fa4", "发")
        put("fan1", "翻"); put("fan2", "烦"); put("fan3", "反"); put("fan4", "饭")
        put("fang1", "方"); put("fang2", "房"); put("fang3", "访"); put("fang4", "放")
        put("fei1", "飞"); put("fei2", "肥"); put("fei3", "匪"); put("fei4", "费")
        put("fen1", "分"); put("fen2", "坟"); put("fen3", "粉"); put("fen4", "份")
        put("feng1", "风"); put("feng2", "逢"); put("feng3", "讽"); put("feng4", "凤")
        put("fo2", "佛")
        put("fou3", "否")
        put("fu1", "夫"); put("fu2", "服"); put("fu3", "府"); put("fu4", "父")

        // ── G ──
        put("ga1", "嘎"); put("ga2", "噶"); put("ga3", "尕"); put("ga4", "尬")
        put("gai1", "该"); put("gai3", "改"); put("gai4", "概")
        put("gan1", "干"); put("gan3", "敢"); put("gan4", "干")
        put("gang1", "刚"); put("gang3", "港"); put("gang4", "杠")
        put("gao1", "高"); put("gao3", "搞"); put("gao4", "告")
        put("ge1", "哥"); put("ge2", "格"); put("ge3", "葛"); put("ge4", "个")
        put("gei3", "给")
        put("gen1", "根"); put("gen2", "哏"); put("gen3", "艮"); put("gen4", "亘")
        put("geng1", "耕"); put("geng3", "耿"); put("geng4", "更")
        put("gong1", "工"); put("gong3", "巩"); put("gong4", "共")
        put("gou1", "勾"); put("gou3", "狗"); put("gou4", "够")
        put("gu1", "姑"); put("gu2", "骨"); put("gu3", "古"); put("gu4", "故")
        put("gua1", "瓜"); put("gua3", "寡"); put("gua4", "挂")
        put("guai1", "乖"); put("guai3", "拐"); put("guai4", "怪")
        put("guan1", "关"); put("guan3", "管"); put("guan4", "观")
        put("guang1", "光"); put("guang3", "广"); put("guang4", "逛")
        put("gui1", "归"); put("gui3", "鬼"); put("gui4", "贵")
        put("gun1", "滚"); put("gun3", "滚"); put("gun4", "棍")
        put("guo1", "锅"); put("guo2", "国"); put("guo3", "果"); put("guo4", "过")

        // ── H ──
        put("ha1", "哈"); put("ha2", "蛤"); put("ha3", "哈"); put("ha4", "哈")
        put("hai1", "嗨"); put("hai2", "还"); put("hai3", "海"); put("hai4", "害")
        put("han1", "憨"); put("han2", "寒"); put("han3", "喊"); put("han4", "汉")
        put("hang1", "夯"); put("hang2", "航"); put("hang4", "巷")
        put("hao1", "蒿"); put("hao2", "豪"); put("hao3", "好"); put("hao4", "号")
        put("he1", "喝"); put("he2", "和"); put("he4", "贺")
        put("hei1", "黑")
        put("hen2", "痕"); put("hen3", "很"); put("hen4", "恨")
        put("heng1", "哼"); put("heng2", "横"); put("heng4", "横")
        put("hong1", "轰"); put("hong2", "红"); put("hong3", "哄"); put("hong4", "哄")
        put("hou1", "齁"); put("hou2", "猴"); put("hou3", "吼"); put("hou4", "后")
        put("hu1", "呼"); put("hu2", "胡"); put("hu3", "虎"); put("hu4", "互")
        put("hua1", "花"); put("hua2", "华"); put("hua3", "画"); put("hua4", "化")
        put("huai2", "怀"); put("huai4", "坏")
        put("huan1", "欢"); put("huan2", "还"); put("huan3", "缓"); put("huan4", "换")
        put("huang1", "慌"); put("huang2", "黄"); put("huang3", "谎"); put("huang4", "晃")
        put("hui1", "灰"); put("hui2", "回"); put("hui3", "毁"); put("hui4", "会")
        put("hun1", "昏"); put("hun2", "魂"); put("hun4", "混")
        put("huo1", "豁"); put("huo2", "活"); put("huo3", "火"); put("huo4", "或")

        // ── J ──
        put("ji1", "机"); put("ji2", "及"); put("ji3", "几"); put("ji4", "记")
        put("jia1", "家"); put("jia2", "夹"); put("jia3", "假"); put("jia4", "价")
        put("jian1", "间"); put("jian3", "简"); put("jian4", "见")
        put("jiang1", "江"); put("jiang3", "讲"); put("jiang4", "将")
        put("jiao1", "交"); put("jiao2", "嚼"); put("jiao3", "角"); put("jiao4", "叫")
        put("jie1", "接"); put("jie2", "节"); put("jie3", "姐"); put("jie4", "借")
        put("jin1", "今"); put("jin3", "紧"); put("jin4", "进")
        put("jing1", "京"); put("jing3", "景"); put("jing4", "竟")
        put("jiong1", "窘"); put("jiong3", "炯")
        put("jiu1", "纠"); put("jiu3", "九"); put("jiu4", "就")
        put("ju1", "居"); put("ju2", "局"); put("ju3", "举"); put("ju4", "具")
        put("juan1", "捐"); put("juan3", "卷"); put("juan4", "倦")
        put("jue1", "撅"); put("jue2", "决"); put("jue3", "蹶"); put("jue4", "倔")
        put("jun1", "军"); put("jun3", "菌"); put("jun4", "俊")

        // ── K ──
        put("ka1", "咖"); put("ka3", "卡")
        put("kai1", "开"); put("kai3", "凯"); put("kai4", "忾")
        put("kan1", "刊"); put("kan3", "砍"); put("kan4", "看")
        put("kang1", "康"); put("kang2", "扛"); put("kang4", "抗")
        put("kao1", "考"); put("kao3", "烤"); put("kao4", "靠")
        put("ke1", "科"); put("ke2", "咳"); put("ke3", "可"); put("ke4", "课")
        put("ke3", "可") // overridden — intentional: ke3 可 is already set
        put("ken3", "肯"); put("ken4", "裉")
        put("keng1", "坑")
        put("kong1", "空"); put("kong3", "孔"); put("kong4", "控")
        put("kou1", "抠"); put("kou3", "口"); put("kou4", "扣")
        put("ku1", "哭"); put("ku3", "苦"); put("ku4", "库")
        put("kua1", "夸"); put("kua3", "垮"); put("kua4", "跨")
        put("kuai1", "蒯"); put("kuai3", "块"); put("kuai4", "快")
        put("kuan1", "宽"); put("kuan3", "款")
        put("kuang1", "匡"); put("kuang2", "狂"); put("kuang3", "夼"); put("kuang4", "矿")
        put("kui1", "亏"); put("kui2", "葵"); put("kui3", "傀"); put("kui4", "愧")
        put("kun1", "昆"); put("kun3", "捆"); put("kun4", "困")
        put("kuo4", "扩")

        // ── L ──
        put("la1", "拉"); put("la2", "旯"); put("la3", "喇"); put("la4", "辣")
        put("lai2", "来"); put("lai4", "赖")
        put("lan2", "蓝"); put("lan3", "懒"); put("lan4", "烂")
        put("lang1", "啷"); put("lang2", "狼"); put("lang3", "朗"); put("lang4", "浪")
        put("lao1", "捞"); put("lao2", "劳"); put("lao3", "老"); put("lao4", "涝")
        put("le1", "肋"); put("le4", "乐")
        put("lei1", "勒"); put("lei2", "雷"); put("lei3", "垒"); put("lei4", "类")
        put("leng1", "棱"); put("leng3", "冷"); put("leng4", "愣")
        put("li1", "哩"); put("li2", "离"); put("li3", "里"); put("li4", "力")
        put("lia3", "俩")
        put("lian1", "连"); put("lian2", "连"); put("lian3", "脸"); put("lian4", "练")
        put("liang1", "凉"); put("liang2", "良"); put("liang3", "两"); put("liang4", "亮")
        put("liao1", "撩"); put("liao2", "辽"); put("liao3", "了"); put("liao4", "料")
        put("lie1", "咧"); put("lie3", "咧"); put("lie4", "列")
        put("lin1", "拎"); put("lin2", "林"); put("lin3", "凛"); put("lin4", "吝")
        put("ling1", "凌"); put("ling2", "零"); put("ling3", "领"); put("ling4", "另")
        put("liu1", "溜"); put("liu2", "刘"); put("liu3", "柳"); put("liu4", "六")
        put("long1", "隆"); put("long2", "龙"); put("long3", "拢"); put("long4", "弄")
        put("lou1", "搂"); put("lou2", "楼"); put("lou3", "篓"); put("lou4", "漏")
        put("lu1", "噜"); put("lu2", "卢"); put("lu3", "鲁"); put("lu4", "路")
        put("lü2", "驴"); put("lü3", "旅"); put("lü4", "律")
        put("lv2", "驴"); put("lv3", "旅"); put("lv4", "律")   // 兼容 ASCII 的 v 代替 ü
        put("luan2", "峦"); put("luan3", "卵"); put("luan4", "乱")
        put("lun1", "抡"); put("lun2", "轮"); put("lun4", "论")
        put("luo1", "啰"); put("luo2", "罗"); put("luo3", "裸"); put("luo4", "落")

        // ── M ──
        put("ma1", "妈"); put("ma2", "麻"); put("ma3", "马"); put("ma4", "骂")
        put("mai2", "埋"); put("mai3", "买"); put("mai4", "卖")
        put("man1", "颟"); put("man2", "蛮"); put("man3", "满"); put("man4", "慢")
        put("mang2", "忙"); put("mang3", "莽")
        put("mao1", "猫"); put("mao2", "毛"); put("mao3", "卯"); put("mao4", "冒")
        put("me1", "么")
        put("mei2", "没"); put("mei3", "美"); put("mei4", "妹")
        put("men1", "闷"); put("men2", "门"); put("men4", "闷")
        put("meng1", "蒙"); put("meng2", "盟"); put("meng3", "猛"); put("meng4", "梦")
        put("mi1", "眯"); put("mi2", "迷"); put("mi3", "米"); put("mi4", "密")
        put("mian2", "眠"); put("mian3", "免"); put("mian4", "面")
        put("miao1", "喵"); put("miao2", "苗"); put("miao3", "秒"); put("miao4", "妙")
        put("mie1", "咩"); put("mie4", "灭")
        put("min2", "民"); put("min3", "敏")
        put("ming1", "明"); put("ming2", "名"); put("ming3", "酩"); put("ming4", "命")
        put("miu4", "谬")
        put("mo1", "摸"); put("mo2", "模"); put("mo3", "抹"); put("mo4", "末")
        put("mou1", "哞"); put("mou2", "谋"); put("mou3", "某")
        put("mu1", "母"); put("mu2", "模"); put("mu3", "亩"); put("mu4", "木")

        // ── N ──
        put("na1", "那"); put("na2", "拿"); put("na3", "哪"); put("na4", "那")
        put("nai3", "奶"); put("nai4", "耐")
        put("nan1", "囡"); put("nan2", "男"); put("nan3", "腩"); put("nan4", "难")
        put("nang1", "囔"); put("nang2", "囊"); put("nang3", "攮"); put("nang4", "齉")
        put("nao1", "孬"); put("nao2", "挠"); put("nao3", "脑"); put("nao4", "闹")
        put("ne1", "呢"); put("ne4", "讷")
        put("nei3", "馁"); put("nei4", "内")
        put("nen4", "嫩")
        put("neng2", "能")
        put("ni1", "妮"); put("ni2", "泥"); put("ni3", "你"); put("ni4", "逆")
        put("nian1", "蔫"); put("nian2", "年"); put("nian3", "捻"); put("nian4", "念")
        put("niang2", "娘"); put("niang4", "酿")
        put("niao3", "鸟"); put("niao4", "尿")
        put("nie1", "捏"); put("nie4", "聂")
        put("nin2", "您")
        put("ning2", "宁"); put("ning3", "拧"); put("ning4", "宁")
        put("niu1", "妞"); put("niu2", "牛"); put("niu3", "扭"); put("niu4", "拗")
        put("nong2", "农"); put("nong4", "弄")
        put("nu2", "奴"); put("nu3", "努"); put("nu4", "怒")
        put("nü3", "女")
        put("nv3", "女")   // 兼容 ASCII 的 v 代替 ü
        put("nuan3", "暖")
        put("nuo2", "挪"); put("nuo4", "诺")

        // ── O ──
        put("o1", "噢"); put("o2", "哦"); put("o4", "哦")
        put("ou1", "欧"); put("ou3", "偶"); put("ou4", "呕")

        // ── P ──
        put("pa1", "趴"); put("pa2", "爬"); put("pa3", "帕"); put("pa4", "怕")
        put("pai1", "拍"); put("pai2", "排"); put("pai3", "迫"); put("pai4", "派")
        put("pan1", "攀"); put("pan2", "盘"); put("pan3", "盼"); put("pan4", "判")
        put("pang1", "乓"); put("pang2", "旁"); put("pang3", "耪"); put("pang4", "胖")
        put("pao1", "抛"); put("pao2", "袍"); put("pao3", "跑"); put("pao4", "泡")
        put("pei1", "胚"); put("pei2", "陪"); put("pei3", "培"); put("pei4", "配")
        put("pen1", "喷"); put("pen2", "盆"); put("pen4", "喷")
        put("peng1", "烹"); put("peng2", "朋"); put("peng3", "捧"); put("peng4", "碰")
        put("pi1", "批"); put("pi2", "皮"); put("pi3", "匹"); put("pi4", "屁")
        put("pian1", "偏"); put("pian2", "便"); put("pian3", "谝"); put("pian4", "片")
        put("piao1", "飘"); put("piao2", "嫖"); put("piao3", "漂"); put("piao4", "票")
        put("pie1", "撇"); put("pie3", "撇")
        put("pin1", "拼"); put("pin2", "贫"); put("pin3", "品"); put("pin4", "聘")
        put("ping1", "乒"); put("ping2", "平")
        put("po1", "坡"); put("po2", "婆"); put("po3", "叵"); put("po4", "破")
        put("pu1", "扑"); put("pu2", "葡"); put("pu3", "普"); put("pu4", "瀑")

        // ── Q ──
        put("qi1", "七"); put("qi2", "其"); put("qi3", "起"); put("qi4", "气")
        put("qia1", "掐"); put("qia3", "卡"); put("qia4", "恰")
        put("qian1", "千"); put("qian2", "前"); put("qian3", "浅"); put("qian4", "欠")
        put("qiang1", "枪"); put("qiang2", "强"); put("qiang3", "抢"); put("qiang4", "呛")
        put("qiao1", "敲"); put("qiao2", "桥"); put("qiao3", "巧"); put("qiao4", "翘")
        put("qie1", "切"); put("qie2", "茄"); put("qie3", "且"); put("qie4", "切")
        put("qin1", "亲"); put("qin2", "琴"); put("qin3", "寝"); put("qin4", "沁")
        put("qing1", "青"); put("qing2", "晴"); put("qing3", "请"); put("qing4", "庆")
        put("qiong2", "穷")
        put("qiu1", "秋"); put("qiu2", "求"); put("qiu3", "糗")
        put("qu1", "区"); put("qu2", "渠"); put("qu3", "取"); put("qu4", "去")
        put("quan1", "圈"); put("quan2", "全"); put("quan3", "犬"); put("quan4", "劝")
        put("que1", "缺"); put("que2", "瘸"); put("que4", "确")
        put("qun1", "逡"); put("qun2", "群")

        // ── R ──
        put("ran2", "然"); put("ran3", "染")
        put("rang1", "嚷"); put("rang2", "瓤"); put("rang3", "壤"); put("rang4", "让")
        put("rao2", "饶"); put("rao3", "扰"); put("rao4", "绕")
        put("re3", "惹"); put("re4", "热")
        put("ren1", "人"); put("ren2", "仁"); put("ren3", "忍"); put("ren4", "认")
        put("reng1", "扔"); put("reng2", "仍")
        put("ri4", "日")
        put("rong2", "容"); put("rong3", "冗")
        put("rou2", "柔"); put("rou4", "肉")
        put("ru2", "如"); put("ru3", "乳"); put("ru4", "入")
        put("ruan3", "软")
        put("rui3", "蕊"); put("rui4", "锐")
        put("run4", "润")
        put("ruo4", "若")

        // ── S ──
        put("sa1", "撒"); put("sa3", "洒"); put("sa4", "萨")
        put("sai1", "塞"); put("sai4", "赛")
        put("san1", "三"); put("san3", "伞"); put("san4", "散")
        put("sang1", "桑"); put("sang3", "嗓"); put("sang4", "丧")
        put("sao1", "骚"); put("sao3", "扫"); put("sao4", "臊")
        put("se4", "色")
        put("sen1", "森")
        put("seng1", "僧")
        put("sha1", "沙"); put("sha2", "啥"); put("sha3", "傻"); put("sha4", "厦")
        put("shai1", "筛"); put("shai3", "色"); put("shai4", "晒")
        put("shan1", "山"); put("shan3", "闪"); put("shan4", "善")
        put("shang1", "商"); put("shang3", "赏"); put("shang4", "上")
        put("shao1", "烧"); put("shao2", "勺"); put("shao3", "少"); put("shao4", "绍")
        put("she1", "奢"); put("she2", "蛇"); put("she3", "舍"); put("she4", "社")
        put("shei2", "谁")
        put("shen1", "深"); put("shen2", "神"); put("shen3", "审"); put("shen4", "甚")
        put("sheng1", "生"); put("sheng2", "绳"); put("sheng3", "省"); put("sheng4", "胜")
        put("shi1", "师"); put("shi2", "十"); put("shi3", "使"); put("shi4", "是")
        put("shou1", "收"); put("shou2", "熟"); put("shou3", "手"); put("shou4", "受")
        put("shu1", "书"); put("shu2", "熟"); put("shu3", "属"); put("shu4", "树")
        put("shua1", "刷"); put("shua3", "耍")
        put("shuai1", "摔"); put("shuai3", "甩"); put("shuai4", "帅")
        put("shuan1", "栓"); put("shuan4", "涮")
        put("shuang1", "双"); put("shuang3", "爽")
        put("shui2", "谁"); put("shui3", "水"); put("shui4", "睡")
        put("shun3", "吮"); put("shun4", "顺")
        put("shuo1", "说"); put("shuo4", "硕")
        put("si1", "司"); put("si3", "死"); put("si4", "四")
        put("song1", "松"); put("song3", "耸"); put("song4", "送")
        put("sou1", "搜"); put("sou3", "叟"); put("sou4", "嗽")
        put("su1", "苏"); put("su2", "俗"); put("su4", "速")
        put("suan1", "酸"); put("suan4", "算")
        put("sui1", "虽"); put("sui2", "随"); put("sui3", "髓"); put("sui4", "岁")
        put("sun1", "孙"); put("sun3", "损")
        put("suo1", "缩"); put("suo3", "所")

        // ── T ──
        put("ta1", "他"); put("ta3", "塔"); put("ta4", "踏")
        put("tai1", "胎"); put("tai2", "台"); put("tai3", "太"); put("tai4", "太")
        put("tan1", "贪"); put("tan2", "谈"); put("tan3", "毯"); put("tan4", "叹")
        put("tang1", "汤"); put("tang2", "唐"); put("tang3", "躺"); put("tang4", "烫")
        put("tao1", "涛"); put("tao2", "逃"); put("tao3", "讨"); put("tao4", "套")
        put("te4", "特")
        put("tei1", "忒")
        put("teng1", "熥"); put("teng2", "疼")
        put("ti1", "踢"); put("ti2", "提"); put("ti3", "体"); put("ti4", "替")
        put("tian1", "天"); put("tian2", "田"); put("tian3", "舔")
        put("tiao1", "挑"); put("tiao2", "条"); put("tiao3", "挑"); put("tiao4", "跳")
        put("tie1", "贴"); put("tie3", "铁"); put("tie4", "帖")
        put("ting1", "听"); put("ting2", "停"); put("ting3", "挺")
        put("tong1", "通"); put("tong2", "同"); put("tong3", "统"); put("tong4", "痛")
        put("tou1", "偷"); put("tou2", "头"); put("tou3", "抖"); put("tou4", "透")
        put("tu1", "突"); put("tu2", "图"); put("tu3", "土"); put("tu4", "兔")
        put("tuan1", "湍"); put("tuan2", "团")
        put("tui1", "推"); put("tui2", "颓"); put("tui3", "腿"); put("tui4", "退")
        put("tun1", "吞"); put("tun2", "屯"); put("tun3", "氽"); put("tun4", "褪")
        put("tuo1", "拖"); put("tuo2", "驼"); put("tuo3", "妥"); put("tuo4", "拓")

        // ── W ──
        put("wa1", "挖"); put("wa2", "娃"); put("wa3", "瓦"); put("wa4", "袜")
        put("wai1", "歪"); put("wai3", "崴"); put("wai4", "外")
        put("wan1", "弯"); put("wan2", "完"); put("wan3", "晚"); put("wan4", "万")
        put("wang1", "汪"); put("wang2", "王"); put("wang3", "网"); put("wang4", "忘")
        put("wei1", "威"); put("wei2", "为"); put("wei3", "伟"); put("wei4", "位")
        put("wen1", "温"); put("wen2", "文"); put("wen3", "稳"); put("wen4", "问")
        put("weng1", "翁"); put("weng3", "蓊"); put("weng4", "瓮")
        put("wo1", "窝"); put("wo3", "我"); put("wo4", "握")
        put("wu1", "乌"); put("wu2", "无"); put("wu3", "五"); put("wu4", "物")

        // ── X ──
        put("xi1", "西"); put("xi2", "习"); put("xi3", "洗"); put("xi4", "细")
        put("xia1", "虾"); put("xia2", "霞"); put("xia3", "下"); put("xia4", "下")
        put("xian1", "先"); put("xian2", "闲"); put("xian3", "显"); put("xian4", "线")
        put("xiang1", "乡"); put("xiang2", "祥"); put("xiang3", "想"); put("xiang4", "向")
        put("xiao1", "消"); put("xiao2", "学"); put("xiao3", "小"); put("xiao4", "笑")
        put("xie1", "些"); put("xie2", "鞋"); put("xie3", "写"); put("xie4", "谢")
        put("xin1", "新"); put("xin2", "寻"); put("xin3", "信"); put("xin4", "信")
        put("xing1", "星"); put("xing2", "行"); put("xing3", "醒"); put("xing4", "性")
        put("xiong1", "兄"); put("xiong2", "熊"); put("xiong3", "囧"); put("xiong4", "嗅")
        put("xiu1", "休"); put("xiu2", "修"); put("xiu3", "宿"); put("xiu4", "秀")
        put("xu1", "需"); put("xu2", "徐"); put("xu3", "许"); put("xu4", "续")
        put("xuan1", "宣"); put("xuan2", "玄"); put("xuan3", "选"); put("xuan4", "炫")
        put("xue1", "削"); put("xue2", "学"); put("xue3", "雪"); put("xue4", "血")
        put("xun1", "勋"); put("xun2", "寻"); put("xun4", "训")

        // ── Y ──
        put("ya1", "压"); put("ya2", "牙"); put("ya3", "哑"); put("ya4", "亚")
        put("yan1", "烟"); put("yan2", "言"); put("yan3", "眼"); put("yan4", "验")
        put("yang1", "央"); put("yang2", "羊"); put("yang3", "养"); put("yang4", "样")
        put("yao1", "要"); put("yao2", "摇"); put("yao3", "咬"); put("yao4", "要")
        put("ye1", "椰"); put("ye2", "爷"); put("ye3", "也"); put("ye4", "夜")
        put("yi1", "一"); put("yi2", "移"); put("yi3", "以"); put("yi4", "意")
        put("yin1", "因"); put("yin2", "银"); put("yin3", "引"); put("yin4", "印")
        put("ying1", "英"); put("ying2", "赢"); put("ying3", "影"); put("ying4", "应")
        put("yo1", "哟")
        put("yong1", "拥"); put("yong2", "泳"); put("yong3", "永"); put("yong4", "用")
        put("you1", "优"); put("you2", "由"); put("you3", "有"); put("you4", "又")
        put("yu1", "于"); put("yu2", "鱼"); put("yu3", "雨"); put("yu4", "与")
        put("yuan1", "冤"); put("yuan2", "元"); put("yuan3", "远"); put("yuan4", "愿")
        put("yue1", "约"); put("yue3", "哕"); put("yue4", "月")
        put("yun1", "晕"); put("yun2", "云"); put("yun3", "允"); put("yun4", "运")

        // ── Z ──
        put("za1", "扎"); put("za2", "杂"); put("za3", "咋")
        put("zai1", "灾"); put("zai3", "载"); put("zai4", "在")
        put("zan1", "簪"); put("zan2", "咱"); put("zan3", "攒"); put("zan4", "赞")
        put("zang1", "脏"); put("zang3", "驵"); put("zang4", "藏")
        put("zao1", "遭"); put("zao2", "凿"); put("zao3", "早"); put("zao4", "造")
        put("ze2", "则"); put("ze4", "仄")
        put("zei2", "贼")
        put("zen3", "怎")
        put("zeng1", "增"); put("zeng4", "赠")
        put("zha1", "扎"); put("zha2", "炸"); put("zha3", "眨"); put("zha4", "炸")
        put("zhai1", "摘"); put("zhai2", "宅"); put("zhai3", "窄"); put("zhai4", "债")
        put("zhan1", "占"); put("zhan3", "展"); put("zhan4", "站")
        put("zhang1", "张"); put("zhang3", "长"); put("zhang4", "丈")
        put("zhao1", "招"); put("zhao2", "着"); put("zhao3", "找"); put("zhao4", "赵")
        put("zhe1", "折"); put("zhe2", "折"); put("zhe3", "者"); put("zhe4", "这")
        put("zhei4", "这")
        put("zhen1", "真"); put("zhen3", "诊"); put("zhen4", "阵")
        put("zheng1", "正"); put("zheng3", "整"); put("zheng4", "正")
        put("zhi1", "知"); put("zhi2", "直"); put("zhi3", "只"); put("zhi4", "至")
        put("zhong1", "中"); put("zhong3", "种"); put("zhong4", "重")
        put("zhou1", "周"); put("zhou2", "轴"); put("zhou3", "肘"); put("zhou4", "皱")
        put("zhu1", "猪"); put("zhu2", "竹"); put("zhu3", "主"); put("zhu4", "住")
        put("zhua1", "抓"); put("zhua3", "爪")
        put("zhuai1", "拽"); put("zhuai3", "拽"); put("zhuai4", "拽")
        put("zhuan1", "专"); put("zhuan3", "转"); put("zhuan4", "赚")
        put("zhuang1", "装"); put("zhuang3", "奘"); put("zhuang4", "壮")
        put("zhui1", "追"); put("zhui3", "坠"); put("zhui4", "坠")
        put("zhun1", "谆"); put("zhun3", "准")
        put("zhuo1", "捉"); put("zhuo2", "着")
        put("zi1", "资"); put("zi3", "子"); put("zi4", "自")
        put("zong1", "宗"); put("zong3", "总"); put("zong4", "纵")
        put("zou1", "邹"); put("zou3", "走"); put("zou4", "奏")
        put("zu1", "租"); put("zu2", "足"); put("zu3", "组")
        put("zuan1", "钻"); put("zuan3", "纂"); put("zuan4", "钻")
        put("zui1", "嘴"); put("zui3", "嘴"); put("zui4", "最")
        put("zun1", "尊"); put("zun3", "撙")
        put("zuo1", "昨"); put("zuo2", "昨"); put("zuo3", "左"); put("zuo4", "做")
    }

    /**
     * 拼写归一化：ü 在 j/q/x 后按标准拼音省去两点（jü→ju、qü→qu、xü→xu）。
     * 和弦引擎的撮口呼输出保留 ü（如 xüe3），查表前统一转成标准拼写；
     * n/l 后的 ü（lü、nü）保持原样，不受影响。
     */
    private fun normalizeKey(raw: String): String =
        raw.replace("jü", "ju")
            .replace("qü", "qu")
            .replace("xü", "xu")

    /**
     * 通过拼音和声调数字转汉字。
     *
     * @param pinyin 拼音小写字母（不含声调），如 "qing"
     * @param tone   声调数字 1-5（1=阴平, 2=阳平, 3=上声, 4=去声, 5=轻声）
     * @return 对应的最常用汉字；未找到返回 null
     */
    fun convert(pinyin: String, tone: Int): String? {
        val base = normalizeKey(pinyin.lowercase())
        // 轻声(5)直接转1声
        val t = if (tone == 5) 1 else tone
        return map["${base}${t}"]
    }

    /**
     * 通过 "拼音+声调数字" 字符串转汉字。
     *
     * @param input 如 "qing2"、"ma3"、"lü4" 或 "lv4"
     * @return 对应的最常用汉字；未找到返回 null
     */
    fun convert(input: String): String? {
        val key = normalizeKey(input.lowercase())
        map[key]?.let { return it }
        // 轻声(5)直接转1声
        if (key.endsWith("5")) {
            return map[key.dropLast(1) + "1"]
        }
        return null
    }

    /**
     * 批量转换，返回每个字符对应汉字的列表（null 表示无法转换）。
     *
     * @param items 每个元素可以是 "qing2" 字符串，或 Pair("qing", 2)
     */
    fun convertAll(vararg items: Any): List<String?> {
        return items.map {
            when (it) {
                is String -> convert(it)
                is Pair<*, *> -> {
                    val pinyin = it.first as? String ?: return@map null
                    val tone = (it.second as? Number)?.toInt() ?: return@map null
                    convert(pinyin, tone)
                }
                else -> null
            }
        }
    }

    /**
     * 练习词库：全部「拼音+声调 → 汉字」条目，按 key 排序保证顺序稳定。
     * 供打字练习抽题（规划失败的目标由调用方过滤）。
     */
    fun entries(): List<Pair<String, String>> =
        map.entries.sortedBy { it.key }.map { it.key to it.value }
}

// ═══════════════════════════════════════════════
// 顶层便捷函数（如果想用静态风格）
// ═══════════════════════════════════════════════

/** 拼音+声调 → 汉字（使用默认单例） */
fun pinyinToHanzi(pinyin: String, tone: Int): String? =
    PinyinToHanzi.instance.convert(pinyin, tone)

/** "拼音+声调数字" → 汉字（使用默认单例） */
fun pinyinToHanzi(input: String): String? =
    PinyinToHanzi.instance.convert(input)

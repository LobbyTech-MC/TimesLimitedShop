# 插件说明

  本插件 TimesLimitedShop 使用BaseAPI表单提供了基岩版商店功能，需要使用MySQL数据库，<br>
  支持购买次数限制、配置自动补全和保存手中物品到商店等额外功能。<br>
  BaseAPI接入文档：https://github.com/zhiyunxigua/BaseAPI/blob/master/docs/FORM.md<br>
  配置介绍详情见默认配置文件注释<br>

# 权限

  插件命令使用权限: tlshop.user<br>
  默认管理员权限: tlshop.admin<br>
  折扣权限: tlshop.group.<组别><br>
  拥有 tlshop.group.<组别> 权限的玩家将获得对应折扣 越往下优先级越高<br>
  如默认配置中 tlshop.group.vip6 拥有6折， 同时拥有 tlshop.discounts.customgroup 的玩家拥有77折权限（越往下优先级越高）<br>
  你也可以在config.yml中自定义折扣组别<br>

# 命令

  1. /tlshop reload  --- 重载插件<br>
  2. /tlshop help  --- 获取商店插件帮助<br>
  3. /tlshop listshop [商店id]  --- 获取(指定商店id的)商店内的所有商品列表<br>
  4. /tlshop saveitem <商店id> <物品id> [<商品名称> <购买价格> <回收价格>]<br>
        --- 将手中的物品新建/覆盖 保存 为/至 指定ID的商店 中的 指定ID物品<br>
  5. /tlshop open <商店id> [玩家名]  --- (为指定玩家)打开指定id的商店<br>

"""One small premium reward in 80% of palace chests, without changing base loot."""
DIAMOND_EQUIPMENT = (
    'diamond_helmet', 'diamond_chestplate', 'diamond_leggings', 'diamond_boots',
    'diamond_sword', 'diamond_axe', 'diamond_pickaxe', 'diamond_shovel', 'diamond_hoe',
)

def premium_reward_pool():
    # 9 equipment + 15 book + 6 empty = 30 weight; 24/30 = 80%.
    return {'rolls':1, 'entries':[
        *[{'type':'minecraft:item','name':'minecraft:'+name,'weight':1} for name in DIAMOND_EQUIPMENT],
        {'type':'minecraft:item','name':'minecraft:book','weight':15,
         'functions':[{'function':'minecraft:enchant_randomly'}]},
        {'type':'minecraft:empty','weight':6},
    ]}

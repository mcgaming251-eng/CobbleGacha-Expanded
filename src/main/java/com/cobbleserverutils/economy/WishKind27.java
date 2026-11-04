package com.cobbleserverutils.economy;
import java.util.function.Consumer;
import static com.cobbleserverutils.economy.ShopModel67.Wallet;

/** Stable identifiers: ordinal is never persisted or accepted as currency authority. */
public enum WishKind27 {
    GACHA("WISH","desejo_de_arceus","Gacha Wish",0xffffff),
    SOLAR("SOLAR","solar_wish","Solar Wish",0xffd269),
    LUNAR("LUNAR","lunar_wish","Lunar Wish",0xc09aff),
    VERDANT("VERDANT","verdant_wish","Verdant Wish",0x72efae);
    public final String currency,itemId,label; public final int color;
    WishKind27(String currency,String itemId,String label,int color){this.currency=currency;this.itemId=itemId;this.label=label;this.color=color;}
    public static WishKind27 parse(String id){if(id==null||id.isBlank())return GACHA;for(var k:values())if(k.name().equals(id)||k.currency.equals(id))return k;throw new IllegalArgumentException("Unknown wish type: "+id);}
    public long balance(Wallet w){return switch(this){case GACHA->w.wishes;case SOLAR->w.solarWishes;case LUNAR->w.lunarWishes;case VERDANT->w.verdantWishes;};}
    public void balance(Wallet w,long n){if(n<0||n>Wishstone17.LIMIT)throw new IllegalArgumentException("Wish bank balance limit reached.");switch(this){case GACHA->w.wishes=n;case SOLAR->w.solarWishes=n;case LUNAR->w.lunarWishes=n;case VERDANT->w.verdantWishes=n;}}
    public static void validate(Wallet w){for(var k:values()){long n=k.balance(w);if(n<0||n>Wishstone17.LIMIT)throw new IllegalArgumentException("Invalid "+k.label+" balance");}}
    public void convert(Wallet w,int amount,Consumer<Wallet> save){
        if(amount<1||amount>10000)throw new IllegalArgumentException("Convert 1 to 10,000 wishes.");
        long cost=(long)amount*160,old=balance(w),stones=w.wishstone;
        if(stones<cost)throw new IllegalArgumentException("Each wish costs 160 Wishstone.");
        if(old>Wishstone17.LIMIT-amount)throw new IllegalArgumentException("Wish bank balance limit reached.");
        try{balance(w,old+amount);w.wishstone-=cost;save.accept(w);}catch(RuntimeException e){balance(w,old);w.wishstone=stones;throw e;}
    }
}

package ccx.plugin;

public class Util {
    public static boolean anyStrictEqualFast(Object[] arr, Object v){for(Object i:arr){if(v==i){return true;}}return false;}
    public static boolean anyEqualFast(Object[] arr,Object v){for(Object i:arr){if(v.equals(i)){return true;}}return false;}
}

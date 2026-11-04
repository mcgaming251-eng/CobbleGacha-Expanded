package com.cobbleserverutils.platform.event;
import java.util.*;import java.lang.reflect.*;
public final class Event<T> {
 private final Class<T> type;public final List<T> listeners=new java.util.concurrent.CopyOnWriteArrayList<>();
 public Event(Class<T> type){this.type=type;}
 public void register(T listener){listeners.add(Objects.requireNonNull(listener));}
 public T invoker(){return type.cast(Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(self,method,args)->{
  Object result=method.getReturnType()==boolean.class?Boolean.TRUE:null;
  for(T listener:listeners){try{result=method.invoke(listener,args);}catch(InvocationTargetException e){throw e.getCause();}if(Boolean.FALSE.equals(result))return false;}
  return result;
 }));}
}
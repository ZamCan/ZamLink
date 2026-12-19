package org.zamcan.zamlink;
public final class Endpoints {
    public static void main(String[] args) throws Exception {
        Main host=new Main(),controller=new Main();
        System.out.println(host.url());
        System.out.println(controller.url());
        try{System.in.read();}finally{host.close();controller.close();System.exit(0);}
    }
}

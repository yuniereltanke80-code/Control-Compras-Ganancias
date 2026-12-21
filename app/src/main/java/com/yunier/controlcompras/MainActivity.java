package com.yunier.controlcompras;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.net.Uri;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.view.*;
import android.widget.*;
import android.text.*;
import org.json.*;
import java.util.*;
import java.text.*;

public class MainActivity extends Activity {
    static class Purchase {
        long id; String date, name, unit; double qty, buy, sell;
        Purchase(long i,String d,String n,double q,String u,double b,double s){id=i;date=d;name=n;qty=q;unit=u;buy=b;sell=s;}
        double investment(){return qty*buy;} double revenue(){return qty*sell;} double profit(){return revenue()-investment();}
    }
    ArrayList<Purchase> items=new ArrayList<>();
    LinearLayout list; EditText date,name,qty,buy,sell,search; Spinner unit; TextView summary;
    Long editing=null; String exportType="csv";

    public void onCreate(Bundle b){super.onCreate(b);load();screen();render();}
    TextView text(String s,int size,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.rgb(25,40,58));
        if(bold)t.setTypeface(null,1);t.setPadding(0,9,0,7);return t;
    }
    EditText input(String hint){EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(15);e.setHint(hint);e.setPadding(12,8,12,8);e.setBackgroundColor(Color.WHITE);return e;}
    LinearLayout.LayoutParams lp(){return new LinearLayout.LayoutParams(-1,-2);}
    Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setTextSize(12);b.setOnClickListener(v->r.run());return b;}
    void screen(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(16,14,16,14);root.setBackgroundColor(0xfff3f6fa);
        ScrollView scroll=new ScrollView(this);LinearLayout body=new LinearLayout(this);body.setOrientation(1);scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        body.addView(text("CONTROL DE COMPRAS Y GANANCIAS",21,true));
        body.addView(text("Registra tus compras y calcula cuánto puedes ganar.",14,false));
        summary=text("",15,true);summary.setPadding(13,13,13,13);summary.setBackgroundColor(0xffe1eaf6);body.addView(summary,lp());
        body.addView(text("Nueva compra",19,true));
        date=input("Fecha de compra");date.setFocusable(false);date.setText(today());date.setOnClickListener(v->pickDate());
        name=input("Nombre del producto");qty=input("Cantidad comprada");buy=input("Precio de compra por unidad");sell=input("Precio de venta por unidad");
        add(body,"Fecha",date);
        add(body,"Producto",name);add(body,"Cantidad",qty);
        body.addView(text("Unidad de medida",13,true));unit=new Spinner(this);
        unit.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"unidades","libras","kg"}));body.addView(unit,lp());
        add(body,"Precio de compra por unidad",buy);add(body,"Precio de venta por unidad",sell);
        body.addView(button("GUARDAR COMPRA",()->save()),lp());
        body.addView(button("CANCELAR EDICIÓN",()->clear()),lp());
        body.addView(text("Historial de compras",19,true));
        search=input("Buscar producto");search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int st,int before,int count){render();}
            public void afterTextChanged(Editable e){}
        });body.addView(search,lp());
        LinearLayout ex=new LinearLayout(this);ex.setOrientation(0);
        ex.addView(button("Exportar Excel (CSV)",()->export("csv")),new LinearLayout.LayoutParams(0,-2,1));
        ex.addView(button("Crear informe PDF",()->export("pdf")),new LinearLayout.LayoutParams(0,-2,1));body.addView(ex);
        list=new LinearLayout(this);list.setOrientation(1);body.addView(list);setContentView(root);
    }
    void add(LinearLayout p,String title,View v){p.addView(text(title,13,true));p.addView(v,lp());}
    String today(){return new SimpleDateFormat("dd/MM/yyyy",Locale.getDefault()).format(new Date());}
    void pickDate(){
        Calendar c=Calendar.getInstance();new DatePickerDialog(this,(v,y,m,d)->date.setText(String.format(Locale.getDefault(),"%02d/%02d/%04d",d,m+1,y)),
            c.get(Calendar.YEAR),c.get(Calendar.MONTH),c.get(Calendar.DAY_OF_MONTH)).show();
    }
    Double number(EditText e){try{return Double.parseDouble(e.getText().toString().trim().replace(',','.'));}catch(Exception x){return null;}}
    void save(){
        String n=name.getText().toString().trim();Double q=number(qty),b=number(buy),s=number(sell);
        if(n.isEmpty()||q==null||b==null||s==null||q<=0||b<0||s<0){Toast.makeText(this,"Completa el producto y usa cantidades y precios válidos.",Toast.LENGTH_LONG).show();return;}
        long id=editing==null?System.currentTimeMillis():editing;
        Purchase p=new Purchase(id,date.getText().toString(),n,q,unit.getSelectedItem().toString(),b,s);
        int index=-1;for(int i=0;i<items.size();i++)if(items.get(i).id==id)index=i;
        if(index<0)items.add(0,p);else items.set(index,p);
        persist();clear();render();Toast.makeText(this,"Compra guardada",Toast.LENGTH_SHORT).show();
    }
    void clear(){editing=null;date.setText(today());name.setText("");qty.setText("");buy.setText("");sell.setText("");unit.setSelection(0);}
    String money(double d){return String.format(Locale.getDefault(),"%,.2f",d);}
    void render(){
        if(list==null)return;list.removeAllViews();double inv=0,rev=0,prof=0;
        for(Purchase p:items){inv+=p.investment();rev+=p.revenue();prof+=p.profit();}
        summary.setText("INVERSIÓN: "+money(inv)+"\nVENTA ESTIMADA: "+money(rev)+"\nGANANCIA ESTIMADA: "+money(prof));
        String query=search.getText().toString().trim().toLowerCase(Locale.ROOT);int count=0;
        for(Purchase p:items){if(!p.name.toLowerCase(Locale.ROOT).contains(query))continue;count++;
            LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(12,8,12,8);card.setBackgroundColor(Color.WHITE);
            card.addView(text(p.name,17,true));card.addView(text(p.date+"  •  "+money(p.qty)+" "+p.unit,13,false));
            card.addView(text("Compra: "+money(p.buy)+" / "+p.unit+"    Venta: "+money(p.sell)+" / "+p.unit,13,false));
            card.addView(text("Inversión: "+money(p.investment())+"\nVenta estimada: "+money(p.revenue())+"\nGanancia estimada: "+money(p.profit()),14,true));
            LinearLayout actions=new LinearLayout(this);actions.setOrientation(0);
            actions.addView(button("Editar",()->edit(p)),new LinearLayout.LayoutParams(0,-2,1));
            actions.addView(button("Eliminar",()->new AlertDialog.Builder(this).setMessage("¿Eliminar la compra de "+p.name+"?")
                .setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{items.remove(p);persist();render();}).show()),new LinearLayout.LayoutParams(0,-2,1));
            card.addView(actions);LinearLayout.LayoutParams params=lp();params.topMargin=9;list.addView(card,params);
        }
        if(count==0)list.addView(text("No hay compras que mostrar.",14,false));
    }
    void edit(Purchase p){editing=p.id;date.setText(p.date);name.setText(p.name);qty.setText(""+p.qty);buy.setText(""+p.buy);sell.setText(""+p.sell);
        String[] units={"unidades","libras","kg"};for(int i=0;i<units.length;i++)if(units[i].equals(p.unit))unit.setSelection(i);
        Toast.makeText(this,"Modifica los datos y pulsa Guardar compra",Toast.LENGTH_LONG).show();}
    void persist(){
        JSONArray a=new JSONArray();try{for(Purchase p:items)a.put(new JSONObject().put("id",p.id).put("date",p.date).put("name",p.name)
            .put("qty",p.qty).put("unit",p.unit).put("buy",p.buy).put("sell",p.sell));}catch(Exception e){}
        getSharedPreferences("data",0).edit().putString("items",a.toString()).apply();
    }
    void load(){
        try{JSONArray a=new JSONArray(getSharedPreferences("data",0).getString("items","[]"));
            for(int i=0;i<a.length();i++){JSONObject o=a.getJSONObject(i);items.add(new Purchase(o.getLong("id"),o.getString("date"),o.getString("name"),
                o.getDouble("qty"),o.getString("unit"),o.getDouble("buy"),o.getDouble("sell")));}}catch(Exception e){items.clear();}
    }
    void export(String type){
        if(items.isEmpty()){Toast.makeText(this,"No hay compras para exportar.",Toast.LENGTH_SHORT).show();return;}
        exportType=type;Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type.equals("csv")?"text/csv":"application/pdf");i.putExtra(Intent.EXTRA_TITLE,type.equals("csv")?"compras_y_ganancias.csv":"informe_compras.pdf");startActivityForResult(i,71);
    }
    protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request!=71||result!=RESULT_OK||data==null||data.getData()==null)return;
        try{if(exportType.equals("csv"))csv(data.getData());else pdf(data.getData());Toast.makeText(this,"Archivo exportado correctamente.",Toast.LENGTH_LONG).show();}
        catch(Exception e){Toast.makeText(this,"Error al exportar: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
    void csv(Uri uri)throws Exception{
        StringBuilder b=new StringBuilder("\uFEFFFecha;Producto;Cantidad;Unidad;Precio compra/unidad;Precio venta/unidad;Inversión;Venta estimada;Ganancia estimada\n");
        for(Purchase p:items)b.append(p.date).append(";").append(p.name.replace("; ",",")).append(";").append(p.qty).append(";").append(p.unit).append(";")
            .append(p.buy).append(";").append(p.sell).append(";").append(p.investment()).append(";").append(p.revenue()).append(";").append(p.profit()).append("\n");
        getContentResolver().openOutputStream(uri).write(b.toString().getBytes("UTF-8"));
    }
    void pdf(Uri uri)throws Exception{
        PdfDocument doc=new PdfDocument();Paint paint=new Paint();paint.setColor(Color.BLACK);paint.setTextSize(10);
        PdfDocument.Page page=doc.startPage(new PdfDocument.PageInfo.Builder(595,842,1).create());Canvas c=page.getCanvas();float y=38;
        paint.setTextSize(16);paint.setFakeBoldText(true);c.drawText("INFORME DE COMPRAS Y GANANCIAS",32,y,paint);paint.setTextSize(10);paint.setFakeBoldText(false);y+=25;
        double inv=0,rev=0,pr=0;for(Purchase p:items){inv+=p.investment();rev+=p.revenue();pr+=p.profit();}
        String[] head={"Inversión total: "+money(inv),"Venta estimada: "+money(rev),"Ganancia estimada: "+money(pr),""};
        for(String s:head){c.drawText(s,32,y,paint);y+=16;}
        for(Purchase p:items){if(y>800)break;c.drawText(p.date+" | "+p.name+" | "+p.qty+" "+p.unit,32,y,paint);y+=14;
            c.drawText("Compra/u "+money(p.buy)+" | Venta/u "+money(p.sell)+" | Inversión "+money(p.investment())+" | Ganancia "+money(p.profit()),32,y,paint);y+=20;}
        doc.finishPage(page);java.io.OutputStream out=getContentResolver().openOutputStream(uri);if(out==null)throw new java.io.IOException("No se pudo abrir el archivo");doc.writeTo(out);out.close();doc.close();
    }
}
const proxy = {'/api':'http://127.0.0.1:8080'}
export default {
  server:{host:'127.0.0.1',port:5173,strictPort:true,proxy},
  preview:{host:'127.0.0.1',port:4173,strictPort:true,proxy}
}

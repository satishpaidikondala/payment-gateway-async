const path = require('path');

module.exports = {
  entry: './src/sdk/PaymentGateway.js',
  output: {
    filename: 'checkout.js',
    path: path.resolve(__dirname, 'dist'),
    library: {
       name: 'PaymentGateway',
       type: 'umd',
       export: 'default' 
    },
    // libraryTarget: 'umd' is deprecated in webpack 5 in favor of library.type
    // But 'umd' target on 'window' works best with libraryTarget: 'umd' legacy style sometimes.
    // I'll stick to simple config for broad compatibility or latest if I installed webpack 5.
    // Let's use legacy config which is robust.
    globalObject: 'this'
  },
  module: {
    rules: [
      {
        test: /\.css$/i,
        use: ['style-loader', 'css-loader'],
      },
      {
         test: /\.js$/,
         exclude: /node_modules/,
         use: {
             loader: 'babel-loader',
             options: { presets: ['@babel/preset-env'] }
         }
      }
    ],
  },
};
